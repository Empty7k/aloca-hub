package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.cargo.CargoRequestDTO;
import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.cargo.ConsultarCargoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.cargo.CriarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.AtualizarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ExcluirCargoUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.github.empty7k.alocahub.usecase.cargo.ListarCargosUseCase;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/cargos")
@RequiredArgsConstructor
public class CargoController {

    private final CriarCargoUseCase criarCargoUseCase;
    private final ConsultarCargoPorIdUseCase consultarCargoPorIdUseCase;
    private final ListarCargosUseCase listarCargosUseCase;
    private final AtualizarCargoUseCase atualizarCargoUseCase;
    private final ExcluirCargoUseCase excluirCargoUseCase;

    @PostMapping
    public ResponseEntity<CadastroResponseDTO> criar(
            @Valid @RequestBody CargoRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(criarCargoUseCase.executar(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CargoResponseDTO> buscarPorId(
            @PathVariable("id") Integer id) {
        return ResponseEntity.ok(consultarCargoPorIdUseCase.executar(id));
    }

    @GetMapping
    public Page<CargoResponseDTO> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page) {

        Pageable pageable = PageRequest.of(page, 10);

        return listarCargosUseCase.executar(pageable);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CargoResponseDTO> atualizar(
        @PathVariable("id") Integer id,
        @Valid @RequestBody CargoRequestDTO request) {

    return ResponseEntity.ok(atualizarCargoUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable("id") Integer id) {
        excluirCargoUseCase.executar(id);

    return ResponseEntity.noContent().build();
    }
}