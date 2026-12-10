package br.com.oxtrend.api.modules.ativos.repository;

import br.com.oxtrend.api.modules.ativos.entity.TrocaCilindro;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrocaCilindroRepository extends JpaRepository<TrocaCilindro, UUID> {

    @EntityGraph(attributePaths = {"trocadoPorUsuario", "pontoMonitoramento"})
    Optional<TrocaCilindro> findFirstByEmpresaIdAndPontoMonitoramentoIdAndDataRetiradaIsNullOrderByDataInstalacaoDesc(
            UUID empresaId,
            UUID pontoMonitoramentoId
    );

    @EntityGraph(attributePaths = {"trocadoPorUsuario", "pontoMonitoramento"})
    List<TrocaCilindro> findAllByEmpresaIdAndPontoMonitoramentoIdOrderByDataInstalacaoDesc(
            UUID empresaId,
            UUID pontoMonitoramentoId
    );

    List<TrocaCilindro> findAllByEmpresaIdAndNumeroSerieCilindro(UUID empresaId, String numeroSerieCilindro);
}