package io.github.empty7k.alocahub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000L;

    private final boolean enabled;
    private final int loginRequestsPerMinute;
    private final int apiRequestsPerMinute;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(
            boolean enabled,
            int loginRequestsPerMinute,
            int apiRequestsPerMinute,
            ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.loginRequestsPerMinute = loginRequestsPerMinute;
        this.apiRequestsPerMinute = apiRequestsPerMinute;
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
        String bucket = isLogin ? "login" : "api";
        int limit = isLogin ? loginRequestsPerMinute : apiRequestsPerMinute;
        String key = extrairIp(request) + ":" + bucket;

        long agora = System.currentTimeMillis();
        WindowCounter counter = counters.compute(key, (k, existente) -> {
            if (existente == null || agora - existente.windowStart >= WINDOW_MILLIS) {
                return new WindowCounter(agora, new AtomicInteger(1));
            }
            existente.count.incrementAndGet();
            return existente;
        });

        if (counter.count.get() > limit) {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Limite de requisições excedido. Tente novamente em instantes."
            );
            problem.setTitle("Muitas requisições");
            problem.setProperty("timestamp", OffsetDateTime.now());

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write(objectMapper.writeValueAsString(problem));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String extrairIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].strip();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private record WindowCounter(long windowStart, AtomicInteger count) {
    }
}
