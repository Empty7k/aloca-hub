package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.curso.CursoRequestDTO;
import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.curso.AtualizarCursoUseCase;
import io.github.empty7k.alocahub.usecase.curso.BuscarCursoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.curso.CriarCursoUseCase;
import io.github.empty7k.alocahub.usecase.curso.ExcluirCursoUseCase;
import io.github.empty7k.alocahub.usecase.curso.ListarCursosUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
@RestController
@RequestMapping("/cursos")
@RequiredArgsConstructor
@Tag(name = "Cursos", description = "Catálogo de cursos de graduação")
public class CursoController {

    private final CriarCursoUseCase criarCursoUseCase;
    private final BuscarCursoPorIdUseCase buscarCursoPorIdUseCase;
    private final ListarCursosUseCase listarCursosUseCase;
    private final AtualizarCursoUseCase atualizarCursoUseCase;
    private final ExcluirCursoUseCase excluirCursoUseCase;

    @PostMapping
    @Operation(summary = "Cadastrar curso de graduação")
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody CursoRequestDTO request) {
        CadastroResponseDTO criado = criarCursoUseCase.executar(request);
        log.info("Curso criado: cursoId={}", criado.id());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar curso de graduação por ID")
    public ResponseEntity<CursoResponseDTO> buscarPorId(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(buscarCursoPorIdUseCase.executar(id));
    }

    @GetMapping
    @Operation(summary = "Listar cursos ativos com paginação e filtro por nome")
    public ResponseEntity<PagedModel<CursoResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(listarCursosUseCase.executar(nome, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar curso de graduação")
    public ResponseEntity<CursoResponseDTO> atualizar(
            @PathVariable("id") Integer id,
            @Valid @RequestBody CursoRequestDTO request) {
        return ResponseEntity.ok(atualizarCursoUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir curso de graduação logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") Integer id) {
        excluirCursoUseCase.executar(id);
        return ResponseEntity.noContent().build();
    }
}
