
package org.fzl.ebankbot.telegram;

import org.fzl.ebankbot.agents.EBankAIAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;

import java.util.List;
import java.util.Map;

@Component
public class TelegramBot implements SpringLongPollingBot, LongPollingUpdateConsumer {

    private final EBankAIAgent agent;
    private final CreditConversation credits;
    private final String botToken;
    private final TelegramClient telegramClient;
    private final RestClient customerServiceClient;

    public TelegramBot(
            @Value("${TELEGRAM_BOT_TOKEN}") String botToken,
            @Value("${INTERNAL_SERVICE_TOKEN}") String internalToken,
            EBankAIAgent agent,
            CreditConversation credits,
            RestClient.Builder restClientBuilder) {

        this.botToken = botToken;
        this.agent = agent;
        this.credits = credits;
        this.telegramClient = new OkHttpTelegramClient(botToken);

        this.customerServiceClient = restClientBuilder
                .baseUrl("http://localhost:8056")
                .defaultHeader("X-Internal-Token", internalToken)
                .build();
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(List<Update> updates) {
        for (Update update : updates) {
            handleUpdate(update);
        }
    }

    private void handleUpdate(Update update) {

        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        String query = update.getMessage().getText().trim();
        Long chatId = update.getMessage().getChatId();

        if (!update.getMessage().getChat().isUserChat()) {
            sendMessage(chatId, "Please use a private chat.");
            return;
        }

        // Handle account linking before calling Gemini.
        if (query.startsWith("/link")) {
            handleLinkCommand(query, chatId);
            return;
        }

        if (query.equals("/start")) {
            sendMessage(chatId,
                    "Welcome to E-Bank! To link your account, first generate a linking code from your authenticated banking application, then send /link followed by your code.");
            return;
        }

        String response = credits.handle(chatId, query);
        if (response == null) {
            response = agent.chat(query);
        }

        if (response == null || response.isBlank()) {
            response = "Sorry, I couldn't generate a response.";
        }

        if (response.length() > 4000) {
            response = response.substring(0, 4000) + "...";
        }

        sendMessage(chatId, response);
    }

    private void handleLinkCommand(String query, Long chatId) {

        String[] parts = query.split("\\s+");

        if (parts.length != 2 || !parts[0].equals("/link")
                || !parts[1].matches("\\d{8}")) {
            sendMessage(chatId,
                    "Invalid format. Use: /link followed by your 8-digit linking code.");
            return;
        }

        try {
            String response = customerServiceClient.post()
                    .uri("/internal/telegram/link")
                    .body(Map.of(
                            "code", parts[1],
                            "chatId", chatId
                    ))
                    .retrieve()
                    .body(String.class);

            sendMessage(chatId,
                    "Your Telegram account has been linked successfully! You can now use E-Bank services.");

        } catch (RestClientResponseException e) {

            HttpStatusCode status = e.getStatusCode();

            if (status.value() == 401) {
                sendMessage(chatId, "Internal authentication failed. Please contact support.");
            } else if (status.value() == 400 || status.value() == 409) {
                sendMessage(chatId, "This linking code is invalid, expired, or already used.");
            } else {
                sendMessage(chatId, "Unable to link your account. Please try again later.");
            }

        } catch (Exception e) {
            sendMessage(chatId,
                    "The banking service is currently unavailable. Please try again later.");
        }
    }

    private void sendMessage(Long chatId, String text) {

        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(text)
                .build();

        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            System.err.println("Unable to send Telegram message: " + e.getMessage());
        }
    }
}
