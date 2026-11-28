package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemRequestDTO;
import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.linguagem.AtualizarLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.BuscarLinguagemPorIdUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.CriarLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.ExcluirLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.ListarLinguagensUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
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

@Slf4j
@RestController
@RequestMapping("/linguagens")
@RequiredArgsConstructor
public class LinguagemController {

    private final BuscarLinguagemPorIdUseCase buscarLinguagemPorIdUseCase;
    private final CriarLinguagemUseCase criarLinguagemUseCase;
    private final ListarLinguagensUseCase listarLinguagensUseCase;
    private final AtualizarLinguagemUseCase atualizarLinguagemUseCase;
    private final ExcluirLinguagemUseCase excluirLinguagemUseCase;

    @GetMapping("/{id}")
    public ResponseEntity<LinguagemResponseDTO> buscarPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(buscarLinguagemPorIdUseCase.executar(id));
    }

    @GetMapping
    public Page<LinguagemResponseDTO> listar(@RequestParam(defaultValue = "0") @Min(0) int page) {
        Pageable pageable = PageRequest.of(page, 10);

        return listarLinguagensUseCase.executar(pageable);
    }

    @PostMapping
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody LinguagemRequestDTO request) {
        CadastroResponseDTO criado = criarLinguagemUseCase.executar(request);

        log.info("Linguagem de Programação criada: linguagemId={}", criado.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<LinguagemResponseDTO> atualizar(@PathVariable Integer id, @Valid @RequestBody LinguagemRequestDTO request) {
        return ResponseEntity.ok(atualizarLinguagemUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Integer id) {
        excluirLinguagemUseCase.executar(id);

        return ResponseEntity.noContent().build();
    }
}
