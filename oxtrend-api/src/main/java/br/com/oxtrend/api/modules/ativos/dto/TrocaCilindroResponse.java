package br.com.oxtrend.api.modules.ativos.dto;

import br.com.oxtrend.api.modules.ativos.entity.TrocaCilindro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TrocaCilindroResponse(
        UUID id,
        UUID empresaId,
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        UUID trocadoPorUsuarioId,
        String trocadoPorUsuarioNome,
        String numeroSerieCilindro,
        String fornecedorGas,
        LocalDate dataValidadeTesteHidrostatico,
        BigDecimal pressaoInicialMedidaBar,
        BigDecimal pressaoFinalRetiradaBar,
        OffsetDateTime dataInstalacao,
        OffsetDateTime dataRetirada,
        String observacoes
) {
    public static TrocaCilindroResponse from(TrocaCilindro troca) {
        return new TrocaCilindroResponse(
                troca.getId(),
                troca.getEmpresa().getId(),
                troca.getPontoMonitoramento().getId(),
                troca.getPontoMonitoramento().getNomeIdentificacao(),
                troca.getTrocadoPorUsuario() != null ? troca.getTrocadoPorUsuario().getId() : null,
                troca.getTrocadoPorUsuario() != null ? troca.getTrocadoPorUsuario().getNome() : null,
                troca.getNumeroSerieCilindro(),
                troca.getFornecedorGas(),
                troca.getDataValidadeTesteHidrostatico(),
                troca.getPressaoInicialMedidaBar(),
                troca.getPressaoFinalRetiradaBar(),
                troca.getDataInstalacao(),
                troca.getDataRetirada(),
                troca.getObservacoes()
        );
    }
}
