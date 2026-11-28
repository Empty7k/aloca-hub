package io.github.empty7k.alocahub.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.empty7k.alocahub.usecase.trilha.AtualizarTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.CadastrarTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ConsultarTrilhaPorIdUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaRequestDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;


@RestController
@RequestMapping("/trilhas")
@RequiredArgsConstructor
public class TrilhaController {

    private final AtualizarTrilhaUseCase atualizarTrilhaUseCase;
    private final ConsultarTrilhaPorIdUseCase consultarTrilhaPorId;
    private final CadastrarTrilhaUseCase cadastrarTrilhaUseCase;

    @GetMapping("/{id}")
    public TrilhaResponseDTO consultarPorId(@PathVariable Integer id) {
        return consultarTrilhaPorId.executar(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TrilhaResponseDTO> atualizarTrilha(@PathVariable Integer id, @Valid @RequestBody TrilhaRequestDTO request) {
        TrilhaResponseDTO response = atualizarTrilhaUseCase.executar(id, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<CadastroResponseDTO> cadastrarTrilha(@Valid @RequestBody TrilhaRequestDTO request) {
        CadastroResponseDTO response = cadastrarTrilhaUseCase.executar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
