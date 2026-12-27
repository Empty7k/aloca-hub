package io.github.empty7k.alocahub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.OffsetDateTime;

public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000L;
    private static final int DEFAULT_AI_RPM = 20;

    private final boolean enabled;
    private final int loginRequestsPerMinute;
    private final int apiRequestsPerMinute;
    private final int aiRequestsPerMinute;
    private final boolean trustProxyHeaders;
    private final RateLimitStore store;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(
            boolean enabled,
            int loginRequestsPerMinute,
            int apiRequestsPerMinute,
            ObjectMapper objectMapper) {
        this(enabled, loginRequestsPerMinute, apiRequestsPerMinute, DEFAULT_AI_RPM,
                false, new InMemoryRateLimitStore(), objectMapper);
    }

    public RateLimitFilter(
            boolean enabled,
            int loginRequestsPerMinute,
            int apiRequestsPerMinute,
            boolean trustProxyHeaders,
            RateLimitStore store,
            ObjectMapper objectMapper) {
        this(enabled, loginRequestsPerMinute, apiRequestsPerMinute, DEFAULT_AI_RPM,
                trustProxyHeaders, store, objectMapper);
    }

    public RateLimitFilter(
            boolean enabled,
            int loginRequestsPerMinute,
            int apiRequestsPerMinute,
            int aiRequestsPerMinute,
            boolean trustProxyHeaders,
            RateLimitStore store,
            ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.loginRequestsPerMinute = loginRequestsPerMinute;
        this.apiRequestsPerMinute = apiRequestsPerMinute;
        this.aiRequestsPerMinute = aiRequestsPerMinute;
        this.trustProxyHeaders = trustProxyHeaders;
        this.store = store;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (path != null && path.startsWith("/actuator/health")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean isLogin = "POST".equalsIgnoreCase(request.getMethod())
                && ("/auth/login".equals(path) || "/auth/refresh".equals(path));
        boolean isAi = path != null && path.startsWith("/api/ai/");
        String bucket = isLogin ? "login" : isAi ? "ai" : "api";
        int limit = isLogin ? loginRequestsPerMinute : isAi ? aiRequestsPerMinute : apiRequestsPerMinute;
        String key = extrairIp(request) + ":" + bucket;

        int count = store.incrementAndGet(key, WINDOW_MILLIS);
        int remaining = Math.max(0, limit - count);
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (count > limit) {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Limite de requisições excedido. Tente novamente em instantes."
            );
            problem.setTitle("Muitas requisições");
            problem.setProperty("timestamp", OffsetDateTime.now());
            String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
            if (correlationId != null && !correlationId.isBlank()) {
                problem.setProperty(CorrelationIdFilter.MDC_KEY, correlationId);
            }

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write(objectMapper.writeValueAsString(problem));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String extrairIp(HttpServletRequest request) {
        if (trustProxyHeaders) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].strip();
            }
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }
}
