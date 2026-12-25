package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.colaborador.ColaboradorRequestDTO;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorResponseDTO;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.service.ColaboradorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/colaboradores")
@RequiredArgsConstructor
@Tag(name = "Colaboradores", description = "Cadastro e gestão de colaboradores")
public class ColaboradorController {

    private final ColaboradorService colaboradorService;

    @PostMapping
    @Operation(summary = "Cadastrar colaborador")
    public ResponseEntity<ColaboradorResponseDTO> criar(@Valid @RequestBody ColaboradorRequestDTO request) {
        ColaboradorResponseDTO criado = colaboradorService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar colaborador por ID")
    public ResponseEntity<ColaboradorResponseDTO> buscarPorId(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(colaboradorService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Listar colaboradores ativos com paginação e filtros")
    public ResponseEntity<PagedModel<ColaboradorResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome,
            @RequestParam(name = "status", required = false) StatusColaborador status,
            @RequestParam(name = "senioridade", required = false) Senioridade senioridade,
            @RequestParam(name = "cargoId", required = false) Integer cargoId,
            @RequestParam(name = "trilhaId", required = false) Integer trilhaId,
            @RequestParam(name = "linguagemId", required = false) Integer linguagemId) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(
                colaboradorService.listar(nome, status, senioridade, cargoId, trilhaId, linguagemId, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar colaborador")
    public ResponseEntity<ColaboradorResponseDTO> atualizar(
            @PathVariable("id") UUID id,
            @Valid @RequestBody ColaboradorRequestDTO request) {
        return ResponseEntity.ok(colaboradorService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir colaborador logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") UUID id) {
        colaboradorService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
