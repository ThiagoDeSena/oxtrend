package br.com.oxtrend.api.modules.telemetria.dto;

import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.enums.TipoGas;

import java.math.BigDecimal;
import java.util.UUID;

public record IaPontoResumoResponse(
        UUID empresaId,
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        String setorNome,
        UUID dispositivoId,
        String macAddress,
        StatusConexao statusConexao,
        TipoGas tipoGas,
        BigDecimal capacidadeNominalLitros,
        BigDecimal pressaoTrabalhoNormalBar,
        BigDecimal pressaoAlertaBar,
        BigDecimal pressaoCriticaBar
) {
}
