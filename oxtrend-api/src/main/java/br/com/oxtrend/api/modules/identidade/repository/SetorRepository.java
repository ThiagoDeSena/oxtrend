package br.com.oxtrend.api.modules.identidade.repository;

import br.com.oxtrend.api.modules.identidade.entity.Setor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SetorRepository extends JpaRepository<Setor, UUID> {

    List<Setor> findAllByEmpresaIdAndAtivoTrue(UUID empresaId);

    Optional<Setor> findByIdAndEmpresaId(UUID id, UUID empresaId);

    boolean existsByIdAndEmpresaIdAndAtivoTrue(UUID id, UUID empresaId);
}