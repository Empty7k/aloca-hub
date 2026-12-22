package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.vaga.MatchProfissionalDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchingService {

    private final VagaService vagaService;
    private final CandidatoRepository candidatoRepository;
    private final ColaboradorRepository colaboradorRepository;

    public MatchingVagaResponseDTO calcularMatching(UUID vagaId, int minScore) {
        VagaEntity vaga = vagaService.buscarEntidadePorId(vagaId);
        int piso = Math.max(1, minScore);
        Integer trilhaVagaId = vaga.getTrilha() != null ? vaga.getTrilha().getId() : null;
        Set<Integer> linguagensVaga = extrairIdsLinguagens(vaga.getLinguagens());

        List<MatchProfissionalDTO> candidatos = candidatoRepository
                .findByStatusNotIn(List.of(StatusCandidato.REPROVADO, StatusCandidato.CONTRATADO))
                .stream()
                .map(c -> avaliar(
                        c.getId(), c.getNome(), "CANDIDATO", c.getSenioridade(),
                        c.getTrilha() != null ? c.getTrilha().getId() : null,
                        extrairIdsLinguagens(c.getLinguagens()),
                        vaga.getSenioridade(), trilhaVagaId, linguagensVaga))
                .filter(m -> m.score() >= piso)
                .sorted(Comparator.comparingInt(MatchProfissionalDTO::score).reversed()
                        .thenComparing(MatchProfissionalDTO::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<MatchProfissionalDTO> colaboradores = colaboradorRepository
                .findByStatus(StatusColaborador.DISPONIVEL)
                .stream()
                .map(c -> avaliar(
                        c.getId(), c.getNome(), "COLABORADOR", c.getSenioridade(),
                        c.getTrilha() != null ? c.getTrilha().getId() : null,
                        extrairIdsLinguagens(c.getLinguagens()),
                        vaga.getSenioridade(), trilhaVagaId, linguagensVaga))
                .filter(m -> m.score() >= piso)
                .sorted(Comparator.comparingInt(MatchProfissionalDTO::score).reversed()
                        .thenComparing(MatchProfissionalDTO::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();

        return new MatchingVagaResponseDTO(vaga.getId(), vaga.getTitulo(), candidatos, colaboradores);
    }

    private MatchProfissionalDTO avaliar(
            UUID id,
            String nome,
            String tipo,
            Senioridade senioridadeProf,
            Integer trilhaProfId,
            Set<Integer> linguagensProf,
            Senioridade senioridadeVaga,
            Integer trilhaVagaId,
            Set<Integer> linguagensVaga) {

        int scoreSenioridade = calcularScoreSenioridade(senioridadeVaga, senioridadeProf);
        int scoreTrilha = (trilhaVagaId == null || trilhaVagaId.equals(trilhaProfId)) ? 25 : 0;

        List<Integer> emComum = linguagensVaga.stream()
                .filter(linguagensProf::contains)
                .sorted()
                .toList();

        int scoreLinguagens = linguagensVaga.isEmpty()
                ? 45
                : (int) Math.round(45.0 * emComum.size() / linguagensVaga.size());

        return new MatchProfissionalDTO(
                id, nome, tipo, senioridadeProf, trilhaProfId, emComum,
                scoreSenioridade + scoreTrilha + scoreLinguagens
        );
    }

    private int calcularScoreSenioridade(Senioridade vaga, Senioridade profissional) {
        int diff = Math.abs(vaga.ordinal() - profissional.ordinal());
        if (diff == 0) {
            return 30;
        }
        return diff == 1 ? 15 : 0;
    }

    private Set<Integer> extrairIdsLinguagens(Set<LinguagemEntity> linguagens) {
        if (linguagens == null || linguagens.isEmpty()) {
            return Set.of();
        }
        return linguagens.stream().map(LinguagemEntity::getId).collect(Collectors.toSet());
    }
}
