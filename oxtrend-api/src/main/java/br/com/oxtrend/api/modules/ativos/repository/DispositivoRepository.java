package br.com.oxtrend.api.modules.ativos.repository;

import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DispositivoRepository extends JpaRepository<Dispositivo, UUID> {

    // Hot path do Webhook IoT: carrega dispositivo, ponto (limiares), setor e empresa em 1 único SELECT
    @EntityGraph(attributePaths = {"pontoMonitoramento", "pontoMonitoramento.setor", "empresa"})
    Optional<Dispositivo> findByMacAddress(String macAddress);

    @EntityGraph(attributePaths = {"empresa", "pontoMonitoramento", "pontoMonitoramento.setor"})
    List<Dispositivo> findAllByAtivoTrueAndPontoMonitoramentoIsNotNull();

    boolean existsByMacAddress(String macAddress);

    Optional<Dispositivo> findByPontoMonitoramentoId(UUID pontoMonitoramentoId);

    @EntityGraph(attributePaths = {"pontoMonitoramento"})
    List<Dispositivo> findAllByEmpresaIdAndAtivoTrue(UUID empresaId);

    @EntityGraph(attributePaths = {"pontoMonitoramento"})
    Optional<Dispositivo> findByIdAndEmpresaId(UUID id, UUID empresaId);

    @Override
    @EntityGraph(attributePaths = {"pontoMonitoramento"})
    Optional<Dispositivo> findById(UUID id);

    // Para o job futuro detectar hardwares que pararam de comunicar (OFFLINE)
    List<Dispositivo> findAllByStatusConexaoAndUltimaComunicacaoBefore(
            StatusConexao statusConexao,
            OffsetDateTime limite
    );
}