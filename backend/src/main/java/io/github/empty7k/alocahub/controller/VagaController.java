package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.dto.vaga.VagaRequestDTO;
import io.github.empty7k.alocahub.dto.vaga.VagaResponseDTO;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.service.MatchingService;
import io.github.empty7k.alocahub.service.VagaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/vagas")
@RequiredArgsConstructor
@Tag(name = "Vagas", description = "Gestão de vagas abertas e matching de profissionais")
public class VagaController {

    private static final Set<String> ROLES_RECRUTAMENTO = Set.of(
            "ROLE_ADMIN", "ROLE_GESTOR", "ROLE_RECRUTADOR");

    private final VagaService vagaService;
    private final MatchingService matchingService;

    @PostMapping
    @Operation(summary = "Cadastrar vaga")
    public ResponseEntity<VagaResponseDTO> criar(@Valid @RequestBody VagaRequestDTO request) {
        VagaResponseDTO criada = vagaService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar vaga por ID")
    public ResponseEntity<VagaResponseDTO> buscarPorId(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(vagaService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Listar vagas com paginação e filtros")
    public ResponseEntity<PagedModel<VagaResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "empresaId", required = false) UUID empresaId,
            @RequestParam(name = "status", required = false) StatusVaga status,
            @RequestParam(name = "senioridade", required = false) Senioridade senioridade,
            @RequestParam(name = "titulo", required = false) String titulo) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dataAbertura"));
        return ResponseEntity.ok(new PagedModel<>(vagaService.listar(empresaId, status, senioridade, titulo, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar vaga")
    public ResponseEntity<VagaResponseDTO> atualizar(
            @PathVariable("id") UUID id,
            @Valid @RequestBody VagaRequestDTO request) {
        return ResponseEntity.ok(vagaService.atualizar(id, request));
    }

    @PatchMapping("/{id}/fechar")
    @Operation(summary = "Fechar vaga")
    public ResponseEntity<VagaResponseDTO> fechar(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(vagaService.fechar(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir vaga logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") UUID id) {
        vagaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/matching")
    @Operation(summary = "Sugerir candidatos e colaboradores disponíveis compatíveis com a vaga")
    public ResponseEntity<MatchingVagaResponseDTO> matching(
            @PathVariable("id") UUID id,
            @RequestParam(name = "minScore", defaultValue = "0") @Min(0) @Max(100) int minScore,
            Authentication authentication) {
        MatchingVagaResponseDTO resultado = matchingService.calcularMatching(id, minScore);
        boolean podeVerCandidatos = authentication != null
                && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ROLES_RECRUTAMENTO::contains);
        if (!podeVerCandidatos) {
            return ResponseEntity.ok(new MatchingVagaResponseDTO(
                    resultado.vagaId(),
                    resultado.tituloVaga(),
                    List.of(),
                    resultado.colaboradoresDisponiveis()
            ));
        }
        return ResponseEntity.ok(resultado);
    }
}
