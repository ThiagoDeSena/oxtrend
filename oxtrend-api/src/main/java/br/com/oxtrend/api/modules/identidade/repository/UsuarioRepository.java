package br.com.oxtrend.api.modules.identidade.repository;

import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    @EntityGraph(attributePaths = {"empresa", "setor"})
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = {"empresa", "setor"})
    List<Usuario> findAllByEmpresaIdAndAtivoTrue(UUID empresaId);

    @EntityGraph(attributePaths = {"empresa", "setor"})
    Optional<Usuario> findByIdAndEmpresaId(UUID id, UUID empresaId);

    // Filtra assinantes da empresa que enxergam toda a empresa (setor IS NULL) OU pertencem ao setor do ponto
    @Query("""
        SELECT u FROM Usuario u
        WHERE u.empresa.id = :empresaId
          AND u.ativo = true
          AND u.recebeAlertas = true
          AND (u.setor IS NULL OR u.setor.id = :setorId)
    """)
    List<Usuario> findAssinantesElegiveisParaPonto(
            @Param("empresaId") UUID empresaId,
            @Param("setorId") UUID setorId
    );
}