package org.fzl.creditservice.mcp;

import org.fzl.creditservice.dto.TelegramCreditRequestDTO;
import org.fzl.creditservice.services.CreditRequestService;
import org.fzl.creditservice.services.TelegramCreditSubmissionService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.stream.Collectors;

@Component
public class TelegramCreditTools {

    private final TelegramCreditSubmissionService submissions;
    private final CreditRequestService requests;

    public TelegramCreditTools(TelegramCreditSubmissionService submissions,
                               CreditRequestService requests) {
        this.submissions = submissions;
        this.requests = requests;
    }

    @McpTool(name = "submitCreditRequest", description = "Submit a confirmed credit request")
    public String submitCreditRequest(@McpToolParam(description = "Telegram chat id") Long chatId,
                                      @McpToolParam(description = "Amount") BigDecimal amount,
                                      @McpToolParam(description = "Months") Integer durationMonths,
                                      @McpToolParam(description = "Idempotency key") String submissionId) {
        if (amount == null || amount.compareTo(new BigDecimal("0.01")) < 0
                || durationMonths == null || durationMonths < 1) {
            throw new IllegalArgumentException("Invalid amount or duration");
        }
        return submissions.submit(new TelegramCreditRequestDTO(
                chatId, amount, durationMonths, submissionId)).getReference();
    }

    @McpTool(name = "getMyCreditStatus", description = "List the linked client's credit requests")
    public String getMyCreditStatus(@McpToolParam(description = "Telegram chat id") Long chatId) {
        String list = requests.getRequestsByClient(submissions.resolveClientId(chatId)).stream()
                .map(r -> r.getReference() + " | " + r.getAmount() + " | "
                        + r.getDurationMonths() + " months | " + r.getStatus())
                .collect(Collectors.joining("\n"));
        return list.isEmpty() ? "You have no credit requests." : list;
    }
}
