package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.instituicao.InstituicaoRequestDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.instituicao.AtualizarInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ConsultarInstituicaoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.CriarInstituicaoUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/instituicoes")
@RequiredArgsConstructor
public class InstituicaoController {

    private final CriarInstituicaoUseCase criarInstituicaoUseCase;
    private final ConsultarInstituicaoPorIdUseCase consultarInstituicaoPorIdUseCase;
    private final AtualizarInstituicaoUseCase atualizarInstituicaoUseCase;

    @PostMapping
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody InstituicaoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(criarInstituicaoUseCase.executar(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InstituicaoResponseDTO> consultarPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(consultarInstituicaoPorIdUseCase.executar(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InstituicaoResponseDTO> atualizar(
            @PathVariable Integer id,
            @Valid @RequestBody InstituicaoRequestDTO request) {
        return ResponseEntity.ok(atualizarInstituicaoUseCase.executar(id, request));
    }
}
