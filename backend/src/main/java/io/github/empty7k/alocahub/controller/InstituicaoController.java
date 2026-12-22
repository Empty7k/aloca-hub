package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.instituicao.ErroImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.instituicao.ImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoRequestDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.usecase.instituicao.AtualizarInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ConsultarImportacaoInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ConsultarInstituicaoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.CriarInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ExcluirInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ImportarInstituicoesCsvAssincronoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ImportarInstituicoesCsvUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ListarErrosImportacaoInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ListarInstituicoesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/instituicoes")
@RequiredArgsConstructor
@Tag(name = "Instituições de Ensino", description = "Catálogo e importação CSV de instituições de ensino")
public class InstituicaoController {

    private final CriarInstituicaoUseCase criarInstituicaoUseCase;
    private final ConsultarInstituicaoPorIdUseCase consultarInstituicaoPorIdUseCase;
    private final ListarInstituicoesUseCase listarInstituicoesUseCase;
    private final AtualizarInstituicaoUseCase atualizarInstituicaoUseCase;
    private final ExcluirInstituicaoUseCase excluirInstituicaoUseCase;
    private final ImportarInstituicoesCsvUseCase importarInstituicoesCsvUseCase;
    private final ImportarInstituicoesCsvAssincronoUseCase importarInstituicoesCsvAssincronoUseCase;
    private final ConsultarImportacaoInstituicaoUseCase consultarImportacaoInstituicaoUseCase;
    private final ListarErrosImportacaoInstituicaoUseCase listarErrosImportacaoInstituicaoUseCase;

    @PostMapping
    @Operation(summary = "Cadastrar instituição de ensino")
    public ResponseEntity<CadastroResponseDTO> criar(@Valid @RequestBody InstituicaoRequestDTO request) {
        CadastroResponseDTO criado = criarInstituicaoUseCase.executar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar instituição de ensino por ID")
    public ResponseEntity<InstituicaoResponseDTO> consultarPorId(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(consultarInstituicaoPorIdUseCase.executar(id));
    }

    @GetMapping
    @Operation(summary = "Listar instituições ativas com paginação e filtro por nome")
    public ResponseEntity<PagedModel<InstituicaoResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(listarInstituicoesUseCase.executar(nome, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar instituição de ensino")
    public ResponseEntity<InstituicaoResponseDTO> atualizar(
            @PathVariable("id") Integer id,
            @Valid @RequestBody InstituicaoRequestDTO request) {
        return ResponseEntity.ok(atualizarInstituicaoUseCase.executar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir instituição de ensino logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") Integer id) {
        excluirInstituicaoUseCase.executar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/importacoes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importar instituições de ensino via arquivo CSV")
    public ResponseEntity<ImportacaoInstituicaoResponseDTO> importarCsv(
            @RequestParam("arquivo") MultipartFile arquivo) {
        ImportacaoInstituicaoResponseDTO response = importarInstituicoesCsvUseCase.executar(arquivo);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PostMapping(path = "/importacoes/assincrona", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Agendar importação assíncrona de instituições via CSV")
    public ResponseEntity<ImportacaoInstituicaoResponseDTO> importarCsvAssincrono(
            @RequestParam("arquivo") MultipartFile arquivo) {
        ImportacaoInstituicaoResponseDTO response = importarInstituicoesCsvAssincronoUseCase.executar(arquivo);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/instituicoes/importacoes/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.accepted().location(location).body(response);
    }

    @GetMapping("/importacoes/{id}")
    @Operation(summary = "Consultar status e totais de uma importação CSV")
    public ResponseEntity<ImportacaoInstituicaoResponseDTO> consultarImportacao(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(consultarImportacaoInstituicaoUseCase.executar(id));
    }

    @GetMapping("/importacoes/{id}/erros")
    @Operation(summary = "Listar erros por linha de uma importação CSV")
    public ResponseEntity<PagedModel<ErroImportacaoInstituicaoResponseDTO>> listarErrosImportacao(
            @PathVariable("id") Integer id,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(listarErrosImportacaoInstituicaoUseCase.executar(id, pageable)));
    }
}
