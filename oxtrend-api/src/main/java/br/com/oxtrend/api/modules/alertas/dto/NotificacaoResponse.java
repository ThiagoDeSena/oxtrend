package br.com.oxtrend.api.modules.alertas.dto;

import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificacaoResponse(
        UUID id,
        UUID empresaId,
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        UUID setorId,
        String setorNome,
        String titulo,
        String mensagem,
        NivelSeveridade nivelSeveridade,
        StatusIncidente statusIncidente,
        BigDecimal pressaoNoMomentoBar,
        OffsetDateTime leituraOrigemEm,
        String reconhecidoPorNome,
        OffsetDateTime reconhecidoEm,
        String resolvidoPorNome,
        OffsetDateTime resolvidoEm,
        OffsetDateTime createdAt
) {
    public static NotificacaoResponse from(Notificacao notificacao) {
        return new NotificacaoResponse(
                notificacao.getId(),
                notificacao.getEmpresa().getId(),
                notificacao.getPontoMonitoramento().getId(),
                notificacao.getPontoMonitoramento().getNomeIdentificacao(),
                notificacao.getPontoMonitoramento().getSetor().getId(),
                notificacao.getPontoMonitoramento().getSetor().getNome(),
                notificacao.getTitulo(),
                notificacao.getMensagem(),
                notificacao.getNivelSeveridade(),
                notificacao.getStatusIncidente(),
                notificacao.getPressaoNoMomentoBar(),
                notificacao.getLeituraOrigemEm(),
                notificacao.getReconhecidoPorUsuario() != null ? notificacao.getReconhecidoPorUsuario().getNome() : null,
                notificacao.getReconhecidoEm(),
                notificacao.getResolvidoPorUsuario() != null ? notificacao.getResolvidoPorUsuario().getNome() : null,
                notificacao.getResolvidoEm(),
                notificacao.getCreatedAt()
        );
    }
}
