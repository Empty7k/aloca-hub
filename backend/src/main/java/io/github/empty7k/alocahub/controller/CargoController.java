package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.cargo.CargoRequestDTO;
import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.cargo.AtualizarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ConsultarCargoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.cargo.CriarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ExcluirCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ListarCargosUseCase;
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
@RequestMapping("/cargos")
@RequiredArgsConstructor
@Tag(name = "Cargos", description = "Catálogo de cargos profissionais")
public class CargoController {

    private final CriarCargoUseCase criarCargoUseCase;
    private final ConsultarCargoPorIdUseCase consultarCargoPorIdUseCase;
    private final ListarCargosUseCase listarCargosUseCase;
    private final AtualizarCargoUseCase atualizarCargoUseCase;
    private final ExcluirCargoUseCase excluirCargoUseCase;

    @PostMapping
    @Operation(summary = "Cadastrar cargo")
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody CargoRequestDTO request) {
        CadastroResponseDTO criado = criarCargoUseCase.executar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar cargo por ID")
    public ResponseEntity<CargoResponseDTO> buscarPorId(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(consultarCargoPorIdUseCase.executar(id));
    }

    @GetMapping
    @Operation(summary = "Listar cargos ativos com paginação e filtro por nome")
    public ResponseEntity<PagedModel<CargoResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(listarCargosUseCase.executar(nome, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar cargo")
    public ResponseEntity<CargoResponseDTO> atualizar(
            @PathVariable("id") Integer id,
            @Valid @RequestBody CargoRequestDTO request) {
        return ResponseEntity.ok(atualizarCargoUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir cargo logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") Integer id) {
        excluirCargoUseCase.executar(id);
        return ResponseEntity.noContent().build();
    }
}
