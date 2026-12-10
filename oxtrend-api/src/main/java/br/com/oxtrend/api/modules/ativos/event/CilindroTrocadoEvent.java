package br.com.oxtrend.api.modules.ativos.event;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CilindroTrocadoEvent(
        UUID empresaId,
        UUID pontoMonitoramentoId,
        UUID trocadoPorUsuarioId,
        BigDecimal pressaoInicialMedidaBar,
        BigDecimal pressaoAlertaBar,
        OffsetDateTime dataInstalacao
) {
}
