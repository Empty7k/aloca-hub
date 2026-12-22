package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.empresa.EmpresaRequestDTO;
import io.github.empty7k.alocahub.dto.empresa.EmpresaResponseDTO;
import io.github.empty7k.alocahub.service.EmpresaService;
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
import java.util.UUID;

@RestController
@RequestMapping("/empresas")
@RequiredArgsConstructor
@Tag(name = "Empresas", description = "Cadastro e gestão de empresas clientes")
public class EmpresaController {

    private final EmpresaService empresaService;

    @PostMapping
    @Operation(summary = "Cadastrar empresa")
    public ResponseEntity<EmpresaResponseDTO> criar(@Valid @RequestBody EmpresaRequestDTO request) {
        EmpresaResponseDTO criada = empresaService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar empresa por ID")
    public ResponseEntity<EmpresaResponseDTO> buscarPorId(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(empresaService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Listar empresas ativas com paginação e filtro por nome")
    public ResponseEntity<PagedModel<EmpresaResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(empresaService.listar(nome, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar empresa")
    public ResponseEntity<EmpresaResponseDTO> atualizar(
            @PathVariable("id") UUID id,
            @Valid @RequestBody EmpresaRequestDTO request) {
        return ResponseEntity.ok(empresaService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir empresa logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") UUID id) {
        empresaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
