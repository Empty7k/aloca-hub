package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.auditoria.AuditoriaEventoResponseDTO;
import io.github.empty7k.alocahub.entity.AuditoriaEventoEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.repository.AuditoriaEventoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private AuditoriaEventoRepository auditoriaRepository;

    @InjectMocks
    private AuditoriaService auditoriaService;

    @Test
    void deveRegistrarEventoEListarComPaginacao() {
        UUID userId = UUID.randomUUID();
        auditoriaService.registrarComUsuario(userId, AcaoAuditoria.CRIAR, "EMPRESA", "123", "Empresa cadastrada.");

        ArgumentCaptor<AuditoriaEventoEntity> captor = ArgumentCaptor.forClass(AuditoriaEventoEntity.class);
        verify(auditoriaRepository).save(captor.capture());
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(userId);
        assertThat(captor.getValue().getAcao()).isEqualTo(AcaoAuditoria.CRIAR);

        AuditoriaEventoEntity entity = AuditoriaEventoEntity.builder()
                .id(UUID.randomUUID()).usuarioId(userId).acao(AcaoAuditoria.CRIAR)
                .recurso("EMPRESA").recursoId("123").detalhe("Empresa cadastrada.")
                .dataEvento(LocalDateTime.now()).build();
        when(auditoriaRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(entity)));

        Page<AuditoriaEventoResponseDTO> page = auditoriaService.listar(
                "empresa", AcaoAuditoria.CRIAR, userId, PageRequest.of(0, 10));
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().recurso()).isEqualTo("EMPRESA");
    }

    @Test
    void deveIgnorarXForwardedForQuandoTrustProxyDesabilitadoERespeitarQuandoHabilitado() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.20.30.40");
        request.addHeader("X-Forwarded-For", "198.51.100.99, 10.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            auditoriaService.setTrustProxyHeaders(false);
            auditoriaService.registrarComUsuario(UUID.randomUUID(), AcaoAuditoria.CRIAR, "TESTE", "1", "Sem trust");

            auditoriaService.setTrustProxyHeaders(true);
            auditoriaService.registrarComUsuario(UUID.randomUUID(), AcaoAuditoria.CRIAR, "TESTE", "2", "Com trust");

            ArgumentCaptor<AuditoriaEventoEntity> captor = ArgumentCaptor.forClass(AuditoriaEventoEntity.class);
            verify(auditoriaRepository, org.mockito.Mockito.times(2)).save(captor.capture());
            assertThat(captor.getAllValues().get(0).getIpOrigem()).isEqualTo("10.20.30.40");
            assertThat(captor.getAllValues().get(1).getIpOrigem()).isEqualTo("198.51.100.99");
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
