package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaRequestDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;
import io.github.empty7k.alocahub.usecase.trilha.AtualizarTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.CadastrarTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ConsultarTrilhaPorIdUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ExcluirTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ListarTrilhasUseCase;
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

@RestController
@RequestMapping("/trilhas")
@RequiredArgsConstructor
@Tag(name = "Trilhas de Desenvolvimento", description = "Catálogo de trilhas de desenvolvimento")
public class TrilhaController {

    private final AtualizarTrilhaUseCase atualizarTrilhaUseCase;
    private final ConsultarTrilhaPorIdUseCase consultarTrilhaPorId;
    private final CadastrarTrilhaUseCase cadastrarTrilhaUseCase;
    private final ListarTrilhasUseCase listarTrilhasUseCase;
    private final ExcluirTrilhaUseCase excluirTrilhaUseCase;

    @PostMapping
    @Operation(summary = "Cadastrar trilha de desenvolvimento")
    public ResponseEntity<CadastroResponseDTO> cadastrarTrilha(@Valid @RequestBody TrilhaRequestDTO request) {
        CadastroResponseDTO response = cadastrarTrilhaUseCase.executar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar trilha de desenvolvimento por ID")
    public ResponseEntity<TrilhaResponseDTO> consultarPorId(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(consultarTrilhaPorId.executar(id));
    }

    @GetMapping
    @Operation(summary = "Listar trilhas ativas com paginação e filtro por nome")
    public ResponseEntity<PagedModel<TrilhaResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(listarTrilhasUseCase.executar(nome, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar trilha de desenvolvimento")
    public ResponseEntity<TrilhaResponseDTO> atualizarTrilha(
            @PathVariable("id") Integer id,
            @Valid @RequestBody TrilhaRequestDTO request) {
        return ResponseEntity.ok(atualizarTrilhaUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir trilha de desenvolvimento logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") Integer id) {
        excluirTrilhaUseCase.executar(id);
        return ResponseEntity.noContent().build();
    }
}
