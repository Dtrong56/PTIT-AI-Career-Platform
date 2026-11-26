package com.ptit.ai_engine_service.configs;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.CommandLineRunner;

@Configuration
public class GeminiConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    @Bean
    public CommandLineRunner logChatModel(ChatModel chatModel) {
        return args -> {
            System.out.println("Actual ChatModel class: "
                    + chatModel.getClass().getName());

            System.out.println("Actual ChatModel details: "
                    + chatModel);
        };
    }
}