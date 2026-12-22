package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemRequestDTO;
import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.linguagem.AtualizarLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.BuscarLinguagemPorIdUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.CriarLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.ExcluirLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.ListarLinguagensUseCase;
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
@RequestMapping("/linguagens")
@RequiredArgsConstructor
@Tag(name = "Linguagens de Programação", description = "Catálogo de linguagens de programação")
public class LinguagemController {

    private final BuscarLinguagemPorIdUseCase buscarLinguagemPorIdUseCase;
    private final CriarLinguagemUseCase criarLinguagemUseCase;
    private final ListarLinguagensUseCase listarLinguagensUseCase;
    private final AtualizarLinguagemUseCase atualizarLinguagemUseCase;
    private final ExcluirLinguagemUseCase excluirLinguagemUseCase;

    @PostMapping
    @Operation(summary = "Cadastrar linguagem de programação")
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody LinguagemRequestDTO request) {
        CadastroResponseDTO criado = criarLinguagemUseCase.executar(request);
        log.info("Linguagem de Programação criada: linguagemId={}", criado.id());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar linguagem de programação por ID")
    public ResponseEntity<LinguagemResponseDTO> buscarPorId(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(buscarLinguagemPorIdUseCase.executar(id));
    }

    @GetMapping
    @Operation(summary = "Listar linguagens ativas com paginação e filtro por nome")
    public ResponseEntity<PagedModel<LinguagemResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(listarLinguagensUseCase.executar(nome, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar linguagem de programação")
    public ResponseEntity<LinguagemResponseDTO> atualizar(
            @PathVariable("id") Integer id,
            @Valid @RequestBody LinguagemRequestDTO request) {
        return ResponseEntity.ok(atualizarLinguagemUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir linguagem de programação logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") Integer id) {
        excluirLinguagemUseCase.executar(id);
        return ResponseEntity.noContent().build();
    }
}
