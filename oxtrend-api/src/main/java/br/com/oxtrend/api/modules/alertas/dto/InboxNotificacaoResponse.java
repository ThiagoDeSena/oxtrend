package br.com.oxtrend.api.modules.alertas.dto;

import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.entity.NotificacaoDestinatario;
import br.com.oxtrend.api.modules.alertas.enums.CanalNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import br.com.oxtrend.api.modules.alertas.enums.StatusEntregaNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record InboxNotificacaoResponse(
        UUID destinatarioId,
        UUID notificacaoId,
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        String titulo,
        String mensagem,
        NivelSeveridade nivelSeveridade,
        StatusIncidente statusIncidente,
        BigDecimal pressaoNoMomentoBar,
        CanalNotificacao canal,
        StatusEntregaNotificacao statusEntrega,
        OffsetDateTime lidoEm,
        OffsetDateTime createdAt
) {
    public static InboxNotificacaoResponse from(NotificacaoDestinatario dest) {
        Notificacao n = dest.getNotificacao();
        return new InboxNotificacaoResponse(
                dest.getId(),
                n.getId(),
                n.getPontoMonitoramento().getId(),
                n.getPontoMonitoramento().getNomeIdentificacao(),
                n.getTitulo(),
                n.getMensagem(),
                n.getNivelSeveridade(),
                n.getStatusIncidente(),
                n.getPressaoNoMomentoBar(),
                dest.getCanal(),
                dest.getStatusEntrega(),
                dest.getLidoEm(),
                dest.getCreatedAt()
        );
    }
}
