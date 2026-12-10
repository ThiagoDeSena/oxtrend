package br.com.oxtrend.api.modules.ativos.dto;

import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.enums.TipoGas;

import java.math.BigDecimal;
import java.util.UUID;

public record PontoMonitoramentoResponse(
        UUID id,
        UUID empresaId,
        UUID setorId,
        String setorNome,
        String nomeIdentificacao,
        String localizacaoEspecifica,
        TipoGas tipoGas,
        BigDecimal capacidadeNominalLitros,
        BigDecimal pressaoTrabalhoNormalBar,
        BigDecimal pressaoAlertaBar,
        BigDecimal pressaoCriticaBar,
        boolean ativo
) {
    public static PontoMonitoramentoResponse from(PontoMonitoramento ponto) {
        return new PontoMonitoramentoResponse(
                ponto.getId(),
                ponto.getEmpresa().getId(),
                ponto.getSetor().getId(),
                ponto.getSetor().getNome(),
                ponto.getNomeIdentificacao(),
                ponto.getLocalizacaoEspecifica(),
                ponto.getTipoGas(),
                ponto.getCapacidadeNominalLitros(),
                ponto.getPressaoTrabalhoNormalBar(),
                ponto.getPressaoAlertaBar(),
                ponto.getPressaoCriticaBar(),
                ponto.isAtivo()
        );
    }
}
