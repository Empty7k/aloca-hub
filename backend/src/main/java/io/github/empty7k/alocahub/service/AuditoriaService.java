package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.auditoria.AuditoriaEventoResponseDTO;
import io.github.empty7k.alocahub.entity.AuditoriaEventoEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.mapper.AuditoriaMapper;
import io.github.empty7k.alocahub.repository.AuditoriaEventoRepository;
import io.github.empty7k.alocahub.security.SecurityContextAuditor;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final int MAX_IP_LENGTH = 45;
    private static final int MAX_DETALHE_LENGTH = 255;

    private final AuditoriaEventoRepository auditoriaRepository;

    @Value("${security.rate-limit.trust-proxy-headers:false}")
    private boolean trustProxyHeaders;

    void setTrustProxyHeaders(boolean trustProxyHeaders) {
        this.trustProxyHeaders = trustProxyHeaders;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(AcaoAuditoria acao, String recurso, String recursoId, String detalhe) {
        registrarComUsuario(SecurityContextAuditor.getUsuarioAutenticadoId(), acao, recurso, recursoId, detalhe);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarComUsuario(
            UUID usuarioId,
            AcaoAuditoria acao,
            String recurso,
            String recursoId,
            String detalhe) {
        AuditoriaEventoEntity evento = AuditoriaEventoEntity.builder()
                .usuarioId(usuarioId)
                .acao(acao)
                .recurso(recurso)
                .recursoId(recursoId)
                .detalhe(truncar(detalhe, MAX_DETALHE_LENGTH))
                .ipOrigem(extrairIpOrigem())
                .dataEvento(LocalDateTime.now())
                .build();
        auditoriaRepository.save(evento);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaEventoResponseDTO> listar(
            String recurso,
            AcaoAuditoria acao,
            UUID usuarioId,
            Pageable pageable) {
        Specification<AuditoriaEventoEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (recurso != null && !recurso.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("recurso")), recurso.strip().toUpperCase(Locale.ROOT)));
            }
            if (acao != null) {
                predicates.add(cb.equal(root.get("acao"), acao));
            }
            if (usuarioId != null) {
                predicates.add(cb.equal(root.get("usuarioId"), usuarioId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return auditoriaRepository.findAll(spec, pageable).map(AuditoriaMapper::toResponseDTO);
    }

    private String extrairIpOrigem() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
            return null;
        }
        HttpServletRequest request = servletAttrs.getRequest();
        String ip = request.getRemoteAddr();
        if (trustProxyHeaders) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                ip = forwarded.split(",")[0].strip();
            }
        }
        return truncar(ip, MAX_IP_LENGTH);
    }

    private String truncar(String valor, int max) {
        if (valor == null) {
            return null;
        }
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}
