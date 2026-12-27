package io.github.empty7k.alocahub.ai;

import java.util.UUID;

public record EntidadeIndexavelEvent(
        TipoDocumentoAi tipo,
        UUID entidadeId,
        boolean removido
) {
}
