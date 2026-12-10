package br.com.oxtrend.api.modules.telemetria.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record IngestaoTelemetriaResponse(
        Long leituraId,
        UUID dispositivoId,
        UUID pontoMonitoramentoId,
        BigDecimal pressaoAtualBar,
        BigDecimal nivelCalculadoPct,
        OffsetDateTime timestampLeitura,
        boolean duplicada,
        boolean alertaGerado
) {
}
