package br.com.oxtrend.api.modules.telemetria.dto;

import br.com.oxtrend.api.modules.ativos.enums.TipoGas;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record IaDatasetResponse(
        UUID empresaId,
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        TipoGas tipoGas,
        BigDecimal capacidadeNominalLitros,
        BigDecimal pressaoTrabalhoNormalBar,
        BigDecimal pressaoAlertaBar,
        BigDecimal pressaoCriticaBar,
        String cilindroAtualNumeroSerie,
        BigDecimal cilindroAtualPressaoInicialBar,
        OffsetDateTime cilindroAtualInstaladoEm,
        OffsetDateTime janelaInicio,
        OffsetDateTime janelaFim,
        int totalLeituras,
        List<LeituraPontoResponse> leituras
) {
}
