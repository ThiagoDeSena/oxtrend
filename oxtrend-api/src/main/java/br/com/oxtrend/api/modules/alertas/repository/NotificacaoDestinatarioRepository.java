package br.com.oxtrend.api.modules.alertas.repository;

import br.com.oxtrend.api.modules.alertas.entity.NotificacaoDestinatario;
import br.com.oxtrend.api.modules.alertas.enums.CanalNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.StatusEntregaNotificacao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificacaoDestinatarioRepository extends JpaRepository<NotificacaoDestinatario, UUID> {

    @EntityGraph(attributePaths = {"notificacao", "notificacao.pontoMonitoramento"})
    List<NotificacaoDestinatario> findAllByUsuarioIdAndCanalAndStatusEntregaOrderByCreatedAtDesc(
            UUID usuarioId,
            CanalNotificacao canal,
            StatusEntregaNotificacao statusEntrega
    );

    @EntityGraph(attributePaths = {"usuario"})
    List<NotificacaoDestinatario> findAllByNotificacaoId(UUID notificacaoId);

    Optional<NotificacaoDestinatario> findByNotificacaoIdAndUsuarioIdAndCanal(
            UUID notificacaoId,
            UUID usuarioId,
            CanalNotificacao canal
    );

    Optional<NotificacaoDestinatario> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    @EntityGraph(attributePaths = {"notificacao", "notificacao.pontoMonitoramento"})
    List<NotificacaoDestinatario> findTop50ByUsuarioIdAndCanalOrderByCreatedAtDesc(
            UUID usuarioId,
            CanalNotificacao canal
    );

    long countByUsuarioIdAndCanalAndLidoEmIsNull(UUID usuarioId, CanalNotificacao canal);
}