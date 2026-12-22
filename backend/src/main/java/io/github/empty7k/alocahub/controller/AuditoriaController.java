package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.auditoria.AuditoriaEventoResponseDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/auditoria")
@RequiredArgsConstructor
@Tag(name = "Auditoria", description = "Trilha imutável de auditoria LGPD (somente ADMIN)")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @GetMapping
    @Operation(summary = "Listar eventos de auditoria com paginação e filtros")
    public ResponseEntity<PagedModel<AuditoriaEventoResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(name = "recurso", required = false) String recurso,
            @RequestParam(name = "acao", required = false) AcaoAuditoria acao,
            @RequestParam(name = "usuarioId", required = false) UUID usuarioId) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dataEvento"));
        return ResponseEntity.ok(new PagedModel<>(auditoriaService.listar(recurso, acao, usuarioId, pageable)));
    }
}
