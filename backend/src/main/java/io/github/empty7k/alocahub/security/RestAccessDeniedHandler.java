package io.github.empty7k.alocahub.security;

import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.service.AuditoriaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.OffsetDateTime;

public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final AuditoriaService auditoriaService;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this(objectMapper, null);
    }

    public RestAccessDeniedHandler(ObjectMapper objectMapper, AuditoriaService auditoriaService) {
        this.objectMapper = objectMapper;
        this.auditoriaService = auditoriaService;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        if (auditoriaService != null) {
            try {
                auditoriaService.registrar(
                        AcaoAuditoria.ACESSO_NEGADO,
                        "SEGURANCA",
                        null,
                        "Acesso negado em " + request.getMethod() + " " + request.getRequestURI());
            } catch (RuntimeException ignored) {
                // Não interrompe a resposta 403 caso a auditoria falhe momentaneamente.
            }
        }

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                "Você não tem permissão para acessar este recurso."
        );
        problem.setTitle("Acesso negado");
        problem.setProperty("timestamp", OffsetDateTime.now());

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(problem));
    }
}
