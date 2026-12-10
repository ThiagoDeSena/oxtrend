package br.com.oxtrend.api.modules.telemetria.dto;

import br.com.oxtrend.api.modules.ativos.enums.TipoGas;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SerieTemporalResponse(
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        String setorNome,
        TipoGas tipoGas,
        BigDecimal capacidadeNominalLitros,
        BigDecimal pressaoTrabalhoNormalBar,
        BigDecimal pressaoAlertaBar,
        BigDecimal pressaoCriticaBar,
        OffsetDateTime inicio,
        OffsetDateTime fim,
        int totalLeituras,
        List<LeituraPontoResponse> leituras
) {
}
