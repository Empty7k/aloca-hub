package io.github.empty7k.alocahub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void deveGerarUuidQuandoHeaderAusenteELimparMdcAposExecucao() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/cargos");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicReference<String> mdcDuranteChain = new AtomicReference<>();

        FilterChain chain = (request, response) -> mdcDuranteChain.set(MDC.get(CorrelationIdFilter.MDC_KEY));

        filter.doFilter(req, res, chain);

        String header = res.getHeader(CorrelationIdFilter.HEADER_NAME);
        assertThat(header).isNotBlank();
        assertThat(UUID.fromString(header)).isNotNull();
        assertThat(mdcDuranteChain.get()).isEqualTo(header);
        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void devePropagarCorrelationIdValido() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/cargos");
        req.addHeader(CorrelationIdFilter.HEADER_NAME, "  req-123.abc_456  ");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicReference<String> mdcDuranteChain = new AtomicReference<>();

        filter.doFilter(req, res, (request, response) -> mdcDuranteChain.set(MDC.get(CorrelationIdFilter.MDC_KEY)));

        assertThat(res.getHeader(CorrelationIdFilter.HEADER_NAME)).isEqualTo("req-123.abc_456");
        assertThat(mdcDuranteChain.get()).isEqualTo("req-123.abc_456");
        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void deveSubstituirCorrelationIdInvalidoOuMuitoLongo() throws Exception {
        MockHttpServletRequest reqInvalido = new MockHttpServletRequest("GET", "/cargos");
        reqInvalido.addHeader(CorrelationIdFilter.HEADER_NAME, "abc\r\ninjected");
        MockHttpServletResponse resInvalido = new MockHttpServletResponse();

        filter.doFilter(reqInvalido, resInvalido, (request, response) -> { });

        String gerado1 = resInvalido.getHeader(CorrelationIdFilter.HEADER_NAME);
        assertThat(gerado1).isNotEqualTo("abc\r\ninjected");
        assertThat(UUID.fromString(gerado1)).isNotNull();

        MockHttpServletRequest reqLongo = new MockHttpServletRequest("GET", "/cargos");
        reqLongo.addHeader(CorrelationIdFilter.HEADER_NAME, "a".repeat(65));
        MockHttpServletResponse resLongo = new MockHttpServletResponse();

        filter.doFilter(reqLongo, resLongo, (request, response) -> { });

        String gerado2 = resLongo.getHeader(CorrelationIdFilter.HEADER_NAME);
        assertThat(gerado2).hasSize(36);
        assertThat(UUID.fromString(gerado2)).isNotNull();
    }

    @Test
    void deveLimparMdcMesmoQuandoFilterChainLancaExcecao() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/cargos");
        MockHttpServletResponse res = new MockHttpServletResponse();

        assertThatThrownBy(() -> filter.doFilter(req, res, (request, response) -> {
            assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNotBlank();
            throw new ServletException("Falha simulada");
        })).isInstanceOf(ServletException.class);

        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }
}
