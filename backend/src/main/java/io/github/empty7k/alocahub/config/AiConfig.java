package io.github.empty7k.alocahub.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    public static final String DEFAULT_SYSTEM_PROMPT = """
            Você é o Assistente Inteligente de Alocação do AlocaHub.
            Responda em português do Brasil de forma objetiva, precisa e baseada exclusivamente
            nos dados fornecidos pelo contexto recuperado e pelas ferramentas autorizadas.
            Nunca invente nomes, habilidades, datas, disponibilidade ou IDs.
            Quando não houver evidências suficientes no contexto, informe claramente que não
            encontrou registros correspondentes na base.
            Nunca execute nem afirme ter executado alterações ou alocações sem confirmação
            explícita do usuário.
            """;

    @Bean
    @ConditionalOnBean(ChatModel.class)
    public ChatClient alocaHubChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultSystem(DEFAULT_SYSTEM_PROMPT)
                .build();
    }
}
