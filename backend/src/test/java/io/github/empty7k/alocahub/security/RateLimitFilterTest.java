package io.github.empty7k.alocahub.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RateLimitFilterTest {

    @Test
    void deveBloquearQuandoExcederLimiteEResponder429ComHeaders() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(true, 2, 10, new ObjectMapper());
        FilterChain chain = mock(FilterChain.class);

        MockHttpServletRequest req1 = new MockHttpServletRequest("POST", "/auth/login");
        req1.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        filter.doFilter(req1, res1, chain);
        assertThat(res1.getStatus()).isEqualTo(200);
        assertThat(res1.getHeader("X-RateLimit-Limit")).isEqualTo("2");
        assertThat(res1.getHeader("X-RateLimit-Remaining")).isEqualTo("1");

        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/auth/login");
        req2.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilter(req2, res2, chain);
        assertThat(res2.getStatus()).isEqualTo(200);
        assertThat(res2.getHeader("X-RateLimit-Limit")).isEqualTo("2");
        assertThat(res2.getHeader("X-RateLimit-Remaining")).isEqualTo("0");

        MDC.put(CorrelationIdFilter.MDC_KEY, "corr-rate-429");
        MockHttpServletResponse blockedRes;
        try {
            MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/auth/login");
            blockedReq.setRemoteAddr("10.0.0.1");
            blockedRes = new MockHttpServletResponse();
            filter.doFilter(blockedReq, blockedRes, chain);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }

        assertThat(blockedRes.getStatus()).isEqualTo(429);
        assertThat(blockedRes.getHeader("Retry-After")).isEqualTo("60");
        assertThat(blockedRes.getHeader("X-RateLimit-Limit")).isEqualTo("2");
        assertThat(blockedRes.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
        assertThat(blockedRes.getContentType()).contains(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(blockedRes.getContentAsString()).contains("corr-rate-429");
        verify(chain, times(2)).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deveIgnorarActuatorHealth() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(true, 1, 1, new ObjectMapper());
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/actuator/health");
            req.setRemoteAddr("10.0.0.2");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        verify(chain, times(3)).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deveIgnorarXForwardedForQuandoTrustProxyDesativado() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(
                true, 1, 1, false, new InMemoryRateLimitStore(), new ObjectMapper());
        FilterChain chain = mock(FilterChain.class);

        MockHttpServletRequest req1 = new MockHttpServletRequest("GET", "/cargos");
        req1.setRemoteAddr("10.0.0.9");
        req1.addHeader("X-Forwarded-For", "198.51.100.1");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        filter.doFilter(req1, res1, chain);
        assertThat(res1.getStatus()).isEqualTo(200);

        MockHttpServletRequest req2 = new MockHttpServletRequest("GET", "/cargos");
        req2.setRemoteAddr("10.0.0.9");
        req2.addHeader("X-Forwarded-For", "198.51.100.2");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilter(req2, res2, chain);
        assertThat(res2.getStatus()).isEqualTo(429);
    }

    @Test
    void deveUsarXForwardedForQuandoTrustProxyAtivado() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(
                true, 1, 1, true, new InMemoryRateLimitStore(), new ObjectMapper());
        FilterChain chain = mock(FilterChain.class);

        MockHttpServletRequest req1 = new MockHttpServletRequest("GET", "/cargos");
        req1.setRemoteAddr("10.0.0.9");
        req1.addHeader("X-Forwarded-For", "198.51.100.1, 10.0.0.1");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        filter.doFilter(req1, res1, chain);
        assertThat(res1.getStatus()).isEqualTo(200);

        MockHttpServletRequest req2 = new MockHttpServletRequest("GET", "/cargos");
        req2.setRemoteAddr("10.0.0.9");
        req2.addHeader("X-Forwarded-For", "198.51.100.2, 10.0.0.1");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilter(req2, res2, chain);
        assertThat(res2.getStatus()).isEqualTo(200);
    }

    @Test
    void deveAplicarBucketDedicadoParaEndpointsDeIa() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(
                true, 10, 10, 2, false, new InMemoryRateLimitStore(), new ObjectMapper());
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest aiReq = new MockHttpServletRequest("POST", "/api/ai/ask");
            aiReq.setRemoteAddr("10.0.0.5");
            MockHttpServletResponse aiRes = new MockHttpServletResponse();
            filter.doFilter(aiReq, aiRes, chain);
            assertThat(aiRes.getStatus()).isEqualTo(200);
            assertThat(aiRes.getHeader("X-RateLimit-Limit")).isEqualTo("2");
        }

        MockHttpServletRequest blockedAiReq = new MockHttpServletRequest("POST", "/api/ai/ask");
        blockedAiReq.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse blockedAiRes = new MockHttpServletResponse();
        filter.doFilter(blockedAiReq, blockedAiRes, chain);
        assertThat(blockedAiRes.getStatus()).isEqualTo(429);

        // Requisição comum de API continua usando o bucket 'api' (não afetada pelo bucket 'ai')
        MockHttpServletRequest apiReq = new MockHttpServletRequest("GET", "/colaboradores");
        apiReq.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse apiRes = new MockHttpServletResponse();
        filter.doFilter(apiReq, apiRes, chain);
        assertThat(apiRes.getStatus()).isEqualTo(200);
        assertThat(apiRes.getHeader("X-RateLimit-Limit")).isEqualTo("10");
    }

    @Test
    void deveRemoverEntradasExpiradasNoStoreEmMemoria() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-22T05:00:00Z"));
        InMemoryRateLimitStore store = new InMemoryRateLimitStore(clock);

        assertThat(store.incrementAndGet("ip1:api", 60_000L)).isEqualTo(1);
        assertThat(store.incrementAndGet("ip2:api", 60_000L)).isEqualTo(1);
        assertThat(store.size()).isEqualTo(2);

        clock.advanceMillis(30_000L);
        assertThat(store.incrementAndGet("ip3:api", 60_000L)).isEqualTo(1);
        assertThat(store.evictExpired(60_000L)).isEqualTo(0);
        assertThat(store.size()).isEqualTo(3);

        clock.advanceMillis(30_000L);
        assertThat(store.evictExpired(60_000L)).isEqualTo(2);
        assertThat(store.size()).isEqualTo(1);

        clock.advanceMillis(30_000L);
        assertThat(store.incrementAndGet("ip3:api", 60_000L)).isEqualTo(1);
    }

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> current;

        private MutableClock(Instant initial) {
            this.current = new AtomicReference<>(initial);
        }

        private void advanceMillis(long millis) {
            current.updateAndGet(instant -> instant.plusMillis(millis));
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }
}
