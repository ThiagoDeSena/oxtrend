package br.com.oxtrend.api.modules.ativos.repository;

import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PontoMonitoramentoRepository extends JpaRepository<PontoMonitoramento, UUID> {

    @EntityGraph(attributePaths = {"setor"})
    List<PontoMonitoramento> findAllByEmpresaIdAndAtivoTrue(UUID empresaId);

    // Usa o índice idx_ponto_empresa_setor (para operadores restritos a 1 setor)
    @EntityGraph(attributePaths = {"setor"})
    List<PontoMonitoramento> findAllByEmpresaIdAndSetorIdAndAtivoTrue(UUID empresaId, UUID setorId);

    @EntityGraph(attributePaths = {"setor"})
    Optional<PontoMonitoramento> findByIdAndEmpresaId(UUID id, UUID empresaId);

    @Override
    @EntityGraph(attributePaths = {"setor", "empresa"})
    Optional<PontoMonitoramento> findById(UUID id);
}