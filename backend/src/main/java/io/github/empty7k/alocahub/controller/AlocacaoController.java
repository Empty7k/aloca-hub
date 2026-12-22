package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.alocacao.AlocacaoRequestDTO;
import io.github.empty7k.alocahub.dto.alocacao.AlocacaoResponseDTO;
import io.github.empty7k.alocahub.dto.alocacao.EncerrarAlocacaoRequestDTO;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.service.AlocacaoService;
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
import java.util.UUID;

@RestController
@RequestMapping("/alocacoes")
@RequiredArgsConstructor
@Tag(name = "Alocações", description = "Vínculos de alocação entre colaboradores e empresas")
public class AlocacaoController {

    private final AlocacaoService alocacaoService;

    @PostMapping
    @Operation(summary = "Criar alocação de colaborador em empresa")
    public ResponseEntity<AlocacaoResponseDTO> criar(@Valid @RequestBody AlocacaoRequestDTO request) {
        AlocacaoResponseDTO criada = alocacaoService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar alocação por ID")
    public ResponseEntity<AlocacaoResponseDTO> buscarPorId(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(alocacaoService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Listar alocações com paginação e filtros")
    public ResponseEntity<PagedModel<AlocacaoResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "colaboradorId", required = false) UUID colaboradorId,
            @RequestParam(name = "empresaId", required = false) UUID empresaId,
            @RequestParam(name = "status", required = false) StatusAlocacao status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dataInicio"));
        return ResponseEntity.ok(new PagedModel<>(alocacaoService.listar(colaboradorId, empresaId, status, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar alocação")
    public ResponseEntity<AlocacaoResponseDTO> atualizar(
            @PathVariable("id") UUID id,
            @Valid @RequestBody AlocacaoRequestDTO request) {
        return ResponseEntity.ok(alocacaoService.atualizar(id, request));
    }

    @PatchMapping("/{id}/ativar")
    @Operation(summary = "Ativar alocação planejada e atualizar status do colaborador")
    public ResponseEntity<AlocacaoResponseDTO> ativar(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(alocacaoService.ativar(id));
    }

    @PatchMapping("/{id}/encerrar")
    @Operation(summary = "Encerrar alocação e atualizar status do colaborador")
    public ResponseEntity<AlocacaoResponseDTO> encerrar(
            @PathVariable("id") UUID id,
            @RequestBody(required = false) EncerrarAlocacaoRequestDTO request) {
        return ResponseEntity.ok(alocacaoService.encerrar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir alocação logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") UUID id) {
        alocacaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
