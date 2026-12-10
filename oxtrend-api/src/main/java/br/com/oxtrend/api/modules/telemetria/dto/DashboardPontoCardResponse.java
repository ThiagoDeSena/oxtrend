package br.com.oxtrend.api.modules.telemetria.dto;

import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.enums.TipoGas;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DashboardPontoCardResponse(
        UUID pontoMonitoramentoId,
        String nomeIdentificacao,
        String localizacaoEspecifica,
        UUID setorId,
        String setorNome,
        TipoGas tipoGas,
        BigDecimal capacidadeNominalLitros,
        BigDecimal pressaoTrabalhoNormalBar,
        BigDecimal pressaoAlertaBar,
        BigDecimal pressaoCriticaBar,
        UUID dispositivoId,
        String macAddress,
        StatusConexao statusConexao,
        OffsetDateTime ultimaComunicacao,
        BigDecimal pressaoAtualBar,
        BigDecimal nivelCalculadoPct,
        BigDecimal temperaturaCelsius,
        BigDecimal bateriaOuTensaoVolts,
        Short rssiDbm,
        OffsetDateTime ultimaLeituraEm,
        String statusOperacional // NORMAL, ALERTA, CRITICO, SEM_DADOS
) {
}
