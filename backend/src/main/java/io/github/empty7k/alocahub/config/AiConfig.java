package io.github.empty7k.alocahub.config;

import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import org.springframework.ai.tool.execution.DefaultToolExecutionExceptionProcessor;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AiConfig {

    public static final String DEFAULT_SYSTEM_PROMPT = """
            Você é o Assistente Inteligente de Alocação do AlocaHub.
            Responda em português do Brasil de forma objetiva, precisa e baseada exclusivamente
            nos dados fornecidos pelo contexto recuperado e pelas ferramentas autorizadas.
            Você pode utilizar as ferramentas autorizadas para consultar disponibilidade, verificar
            conflitos de alocação, avaliar aderência técnica a vagas e simular alocações.
            Nunca invente nomes, habilidades, datas, disponibilidade ou IDs.
            Quando não houver evidências suficientes no contexto, informe claramente que não
            encontrou registros correspondentes na base.
            Simulações são exclusivamente análises prévias e nunca efetivam alocações no sistema.
            Nunca execute nem afirme ter executado alterações ou alocações sem confirmação
            explícita e manual do usuário.
            """;

    @Bean
    public ToolExecutionExceptionProcessor toolExecutionExceptionProcessor() {
        return DefaultToolExecutionExceptionProcessor.builder()
                .alwaysThrow(false)
                .rethrowExceptions(List.of(AcessoNegadoException.class))
                .build();
    }
}
