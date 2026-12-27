package io.github.empty7k.alocahub.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiIndexacaoEventListener {

    private final AiIndexacaoService aiIndexacaoService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEntidadeIndexavel(EntidadeIndexavelEvent event) {
        try {
            if (event.removido()) {
                aiIndexacaoService.remover(event.tipo(), event.entidadeId());
                return;
            }
            switch (event.tipo()) {
                case COLABORADOR -> aiIndexacaoService.indexarColaborador(event.entidadeId());
                case CANDIDATO -> aiIndexacaoService.indexarCandidato(event.entidadeId());
                case VAGA -> aiIndexacaoService.indexarVaga(event.entidadeId());
            }
        } catch (RuntimeException ex) {
            log.warn("Falha ao sincronizar índice vetorial (tipo={}, id={}): {}",
                    event.tipo(), event.entidadeId(), ex.getMessage());
        }
    }
}
