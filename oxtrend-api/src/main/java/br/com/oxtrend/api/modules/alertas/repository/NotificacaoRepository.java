package br.com.oxtrend.api.modules.alertas.repository;

import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificacaoRepository extends JpaRepository<Notificacao, UUID> {

    // Permite escalonar ALERTA -> CRITICO sem bloquear a emergência crítica
    boolean existsByPontoMonitoramentoIdAndNivelSeveridadeAndStatusIncidenteIn(
            UUID pontoMonitoramentoId,
            NivelSeveridade nivelSeveridade,
            Collection<StatusIncidente> status
    );

    // Busca incidentes abertos/reconhecidos para auto-resolver quando o cilindro for trocado
    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    List<Notificacao> findAllByPontoMonitoramentoIdAndStatusIncidenteIn(
            UUID pontoMonitoramentoId,
            Collection<StatusIncidente> status
    );

    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    List<Notificacao> findAllByEmpresaIdAndStatusIncidenteOrderByCreatedAtDesc(
            UUID empresaId,
            StatusIncidente statusIncidente
    );

    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    List<Notificacao> findAllByEmpresaIdOrderByCreatedAtDesc(UUID empresaId);

    // Variantes filtradas por setor para OPERADOR restrito
    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    List<Notificacao> findAllByEmpresaIdAndPontoMonitoramentoSetorIdAndStatusIncidenteOrderByCreatedAtDesc(
            UUID empresaId,
            UUID setorId,
            StatusIncidente statusIncidente
    );

    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    List<Notificacao> findAllByEmpresaIdAndPontoMonitoramentoSetorIdOrderByCreatedAtDesc(
            UUID empresaId,
            UUID setorId
    );

    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    Optional<Notificacao> findByIdAndEmpresaId(UUID id, UUID empresaId);

    @Override
    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "reconhecidoPorUsuario", "resolvidoPorUsuario"})
    Optional<Notificacao> findById(UUID id);
}