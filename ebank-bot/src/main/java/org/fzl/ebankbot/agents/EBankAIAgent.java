package org.fzl.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/** General assistant. It has no tools, so it cannot read or change bank data. */
@Service
public class EBankAIAgent {
    private final ChatClient chatClient;

    public EBankAIAgent(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultSystem("""
                    You are the E-Bank assistant. Answer general banking questions briefly,
                    in the user's language. You cannot access accounts or create requests.
                    For a loan request tell the user to type /credit, and to follow one /status.
                    Never invent account data or references.
                    """)
                .build();
    }

    public String chat(String query) {
        return chatClient.prompt(query).call().content();
    }

    public Flux<String> chatStream(String query) {
        return chatClient.prompt(query).stream().content();
    }
}
