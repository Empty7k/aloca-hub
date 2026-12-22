package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.empresa.EmpresaRequestDTO;
import io.github.empty7k.alocahub.dto.empresa.EmpresaResponseDTO;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.mapper.EmpresaMapper;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import io.github.empty7k.alocahub.util.CnpjValidatorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final AuditoriaService auditoriaService;

    public EmpresaResponseDTO criar(EmpresaRequestDTO request) {
        String cnpj = sanitizarEValidarCnpj(request.cnpj());
        if (empresaRepository.existsByCnpj(cnpj)) {
            throw new RecursoJaExisteException("Empresa já cadastrada com este CNPJ.");
        }

        EmpresaEntity empresa = EmpresaEntity.builder()
                .razaoSocial(request.razaoSocial().strip())
                .nomeFantasia(request.nomeFantasia().strip())
                .cnpj(cnpj)
                .emailContato(request.emailContato().strip().toLowerCase(Locale.ROOT))
                .telefone(normalizarOpcional(request.telefone()))
                .cidade(request.cidade().strip())
                .uf(request.uf().strip().toUpperCase(Locale.ROOT))
                .ativa(request.ativa() == null || request.ativa())
                .build();

        EmpresaEntity salva = empresaRepository.save(empresa);
        auditoriaService.registrar(AcaoAuditoria.CRIAR, "EMPRESA", salva.getId().toString(), "Empresa cadastrada.");
        return EmpresaMapper.toResponseDTO(salva);
    }

    @Transactional(readOnly = true)
    public EmpresaEntity buscarEntidadePorId(UUID id) {
        return empresaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
    }

    @Transactional(readOnly = true)
    public EmpresaResponseDTO buscarPorId(UUID id) {
        return EmpresaMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Page<EmpresaResponseDTO> listar(String nome, Pageable pageable) {
        Page<EmpresaEntity> page = (nome == null || nome.isBlank())
                ? empresaRepository.listarAtivos(pageable)
                : empresaRepository.listarAtivosPorNome(nome.strip(), pageable);
        return page.map(EmpresaMapper::toResponseDTO);
    }

    public EmpresaResponseDTO atualizar(UUID id, EmpresaRequestDTO request) {
        EmpresaEntity empresa = buscarEntidadePorId(id);
        String cnpj = sanitizarEValidarCnpj(request.cnpj());

        if (empresaRepository.existsByCnpjAndIdNot(cnpj, id)) {
            throw new RecursoJaExisteException("Empresa já cadastrada com este CNPJ.");
        }

        empresa.setRazaoSocial(request.razaoSocial().strip());
        empresa.setNomeFantasia(request.nomeFantasia().strip());
        empresa.setCnpj(cnpj);
        empresa.setEmailContato(request.emailContato().strip().toLowerCase(Locale.ROOT));
        empresa.setTelefone(normalizarOpcional(request.telefone()));
        empresa.setCidade(request.cidade().strip());
        empresa.setUf(request.uf().strip().toUpperCase(Locale.ROOT));
        if (request.ativa() != null) {
            empresa.setAtiva(request.ativa());
        }

        EmpresaEntity salva = empresaRepository.save(empresa);
        auditoriaService.registrar(AcaoAuditoria.ATUALIZAR, "EMPRESA", id.toString(), "Empresa atualizada.");
        return EmpresaMapper.toResponseDTO(salva);
    }

    public void excluir(UUID id) {
        EmpresaEntity empresa = buscarEntidadePorId(id);
        empresaRepository.delete(empresa);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "EMPRESA", id.toString(), "Empresa excluída logicamente.");
    }

    private String sanitizarEValidarCnpj(String cnpj) {
        String digitos = CnpjValidatorUtil.sanitizar(cnpj);
        if (!CnpjValidatorUtil.isValid(digitos)) {
            throw new RequisicaoInvalidaException("CNPJ inválido.");
        }
        return digitos;
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }
}
