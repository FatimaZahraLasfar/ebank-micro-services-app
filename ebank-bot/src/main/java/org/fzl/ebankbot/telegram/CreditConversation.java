package org.fzl.ebankbot.telegram;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Deterministic flow: nothing is sent until the client types CONFIRM. */
@Component
public class CreditConversation {
    private record Draft(BigDecimal amount, Integer months, String submissionId, Instant expiresAt) {}

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditMcpClient mcp;

    public CreditConversation(CreditMcpClient mcp) {
        this.mcp = mcp;
    }

    /** Returns the reply, or null if the message is not part of a credit flow. */
    public String handle(Long chatId, String text) {
        if (text.equals("/status")) {
            try {
                return mcp.call("getMyCreditStatus", Map.of("chatId", chatId));
            } catch (Exception e) {
                return "Status is unavailable. Check that your account is linked and try later.";
            }
        }
        if (text.equals("/cancel")) {
            drafts.remove(chatId);
            return "Cancelled. No request was created.";
        }
        if (text.equals("/credit")) {
            drafts.put(chatId, draft(null, null));
            return "What amount do you want to borrow?";
        }
        Draft d = drafts.get(chatId);
        if (d == null) {
            return null;
        }
        if (d.expiresAt().isBefore(Instant.now())) {
            drafts.remove(chatId);
            return "Your request expired and nothing was created. Type /credit to start again.";
        }
        try {
            if (d.amount() == null) {
                BigDecimal amount = new BigDecimal(text.replace(',', '.'));
                if (amount.compareTo(new BigDecimal("0.01")) < 0) throw new NumberFormatException();
                drafts.put(chatId, draft(amount, null));
                return "Over how many months?";
            }
            if (d.months() == null) {
                int months = Integer.parseInt(text);
                if (months < 1) throw new NumberFormatException();
                drafts.put(chatId, draft(d.amount(), months));
                return "Summary: " + d.amount().toPlainString() + " over " + months
                        + " months.\nType CONFIRM to submit or /cancel.";
            }
        } catch (NumberFormatException e) {
            return "Please send a positive number, or /cancel.";
        }
        if (!text.equalsIgnoreCase("CONFIRM")) {
            return "Type CONFIRM to submit or /cancel.";
        }
        // The draft is kept on failure: a retry reuses the same id, so no duplicate.
        try {
            String reference = mcp.call("submitCreditRequest", Map.of("chatId", chatId,
                    "amount", d.amount(), "durationMonths", d.months(),
                    "submissionId", d.submissionId()));
            drafts.remove(chatId);
            return "Request submitted. Reference: " + reference;
        } catch (Exception e) {
            return "The request was not confirmed. Check that your account is linked, "
                    + "then type CONFIRM to retry or /cancel.";
        }
    }

    private Draft draft(BigDecimal amount, Integer months) {
        return new Draft(amount, months, java.util.UUID.randomUUID().toString(),
                Instant.now().plusSeconds(600));
    }
}
