package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.curso.CursoRequestDTO;
import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.curso.BuscarCursoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.curso.CriarCursoUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/cursos")
@RequiredArgsConstructor
public class CursoController {
    private final CriarCursoUseCase criarCursoUseCase;
    private final BuscarCursoPorIdUseCase buscarCursoPorIdUseCase;

    @PostMapping
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody CursoRequestDTO request) {
        CadastroResponseDTO criado = criarCursoUseCase.executar(request);

        log.info("Curso criado: curso={}", criado.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CursoResponseDTO> buscarPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(buscarCursoPorIdUseCase.executar(id));
    }
}
