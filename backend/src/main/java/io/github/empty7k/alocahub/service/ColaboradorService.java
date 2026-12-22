package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.colaborador.ColaboradorRequestDTO;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.mapper.ColaboradorMapper;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ColaboradorService {

    private final ColaboradorRepository colaboradorRepository;
    private final CargoRepository cargoRepository;
    private final TrilhaRepository trilhaRepository;
    private final CandidatoRepository candidatoRepository;
    private final LinguagemRepository linguagemRepository;
    private final AuditoriaService auditoriaService;

    public ColaboradorResponseDTO criar(ColaboradorRequestDTO request) {
        String email = request.emailCorporativo().strip().toLowerCase(Locale.ROOT);
        if (colaboradorRepository.existsByEmailCorporativoIgnoreCase(email)) {
            throw new RecursoJaExisteException("Colaborador já cadastrado com este e-mail corporativo.");
        }

        CargoEntity cargo = buscarCargo(request.cargoId());
        TrilhaEntity trilha = buscarTrilhaOpcional(request.trilhaId());
        CandidatoEntity candidatoOrigem = buscarEAtualizarCandidatoOrigem(request.candidatoOrigemId());

        ColaboradorEntity colaborador = ColaboradorEntity.builder()
                .nome(request.nome().strip())
                .emailCorporativo(email)
                .telefone(normalizarOpcional(request.telefone()))
                .cargo(cargo)
                .trilha(trilha)
                .candidatoOrigem(candidatoOrigem)
                .senioridade(request.senioridade())
                .status(request.status() != null ? request.status() : StatusColaborador.DISPONIVEL)
                .dataAdmissao(request.dataAdmissao())
                .linguagens(buscarLinguagens(request.linguagemIds()))
                .build();

        ColaboradorEntity salvo = colaboradorRepository.save(colaborador);
        auditoriaService.registrar(AcaoAuditoria.CRIAR, "COLABORADOR", salvo.getId().toString(),
                "Colaborador cadastrado (status=" + salvo.getStatus().name() + ")");
        return ColaboradorMapper.toResponseDTO(salvo);
    }

    @Transactional(readOnly = true)
    public ColaboradorEntity buscarEntidadePorId(UUID id) {
        return colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador não encontrado."));
    }

    @Transactional(readOnly = true)
    public ColaboradorResponseDTO buscarPorId(UUID id) {
        return ColaboradorMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Page<ColaboradorResponseDTO> listar(String nome, StatusColaborador status, Pageable pageable) {
        boolean temNome = nome != null && !nome.isBlank();
        Page<ColaboradorEntity> page;
        if (temNome && status != null) {
            page = colaboradorRepository.listarAtivosPorNomeEStatus(nome.strip(), status, pageable);
        } else if (temNome) {
            page = colaboradorRepository.listarAtivosPorNome(nome.strip(), pageable);
        } else if (status != null) {
            page = colaboradorRepository.listarAtivosPorStatus(status, pageable);
        } else {
            page = colaboradorRepository.listarAtivos(pageable);
        }
        return page.map(ColaboradorMapper::toResponseDTO);
    }

    public ColaboradorResponseDTO atualizar(UUID id, ColaboradorRequestDTO request) {
        ColaboradorEntity colaborador = buscarEntidadePorId(id);
        String email = request.emailCorporativo().strip().toLowerCase(Locale.ROOT);

        if (colaboradorRepository.existsByEmailCorporativoIgnoreCaseAndIdNot(email, id)) {
            throw new RecursoJaExisteException("Colaborador já cadastrado com este e-mail corporativo.");
        }

        colaborador.setNome(request.nome().strip());
        colaborador.setEmailCorporativo(email);
        colaborador.setTelefone(normalizarOpcional(request.telefone()));
        colaborador.setCargo(buscarCargo(request.cargoId()));
        colaborador.setTrilha(buscarTrilhaOpcional(request.trilhaId()));
        colaborador.setCandidatoOrigem(buscarEAtualizarCandidatoOrigem(request.candidatoOrigemId()));
        colaborador.setSenioridade(request.senioridade());
        if (request.status() != null) {
            colaborador.setStatus(request.status());
        }
        colaborador.setDataAdmissao(request.dataAdmissao());
        colaborador.setLinguagens(buscarLinguagens(request.linguagemIds()));

        ColaboradorEntity salvo = colaboradorRepository.save(colaborador);
        auditoriaService.registrar(AcaoAuditoria.ATUALIZAR, "COLABORADOR", id.toString(),
                "Colaborador atualizado (status=" + salvo.getStatus().name() + ")");
        return ColaboradorMapper.toResponseDTO(salvo);
    }

    public void excluir(UUID id) {
        ColaboradorEntity colaborador = buscarEntidadePorId(id);
        colaboradorRepository.delete(colaborador);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "COLABORADOR", id.toString(),
                "Colaborador excluído logicamente.");
    }

    private CargoEntity buscarCargo(Integer cargoId) {
        return cargoRepository.findById(cargoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cargo não encontrado."));
    }

    private TrilhaEntity buscarTrilhaOpcional(Integer trilhaId) {
        if (trilhaId == null) {
            return null;
        }
        return trilhaRepository.findById(trilhaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Trilha de desenvolvimento não encontrada."));
    }

    private CandidatoEntity buscarEAtualizarCandidatoOrigem(UUID candidatoId) {
        if (candidatoId == null) {
            return null;
        }
        CandidatoEntity candidato = candidatoRepository.findById(candidatoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Candidato de origem não encontrado."));
        candidato.setStatus(StatusCandidato.CONTRATADO);
        candidatoRepository.save(candidato);
        return candidato;
    }

    private Set<LinguagemEntity> buscarLinguagens(Set<Integer> linguagemIds) {
        if (linguagemIds == null || linguagemIds.isEmpty()) {
            return new HashSet<>();
        }
        Set<LinguagemEntity> linguagens = new HashSet<>(linguagemRepository.findAllById(linguagemIds));
        if (linguagens.size() != linguagemIds.size()) {
            throw new RecursoNaoEncontradoException("Uma ou mais linguagens de programação não foram encontradas.");
        }
        return linguagens;
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }
}
