package br.com.oxtrend.api.security;

import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class SecurityTestUtils {

    private SecurityTestUtils() {
    }

    public static AuthenticatedUser mockSuperAdmin(UUID userId) {
        Usuario u = Usuario.builder()
                .id(userId)
                .nome("Super Admin")
                .email("admin@oxtrend.com.br")
                .senhaHash("hash")
                .role(RoleUsuario.SUPER_ADMIN)
                .precisaTrocarSenha(false)
                .ativo(true)
                .build();
        AuthenticatedUser authUser = AuthenticatedUser.from(u);
        authenticate(authUser);
        return authUser;
    }

    public static AuthenticatedUser mockAdminEmpresa(UUID userId, UUID empresaId) {
        Empresa empresa = Empresa.builder()
                .id(empresaId)
                .nomeFantasia("Hospital Teste")
                .ativo(true)
                .build();
        Usuario u = Usuario.builder()
                .id(userId)
                .empresa(empresa)
                .nome("Gestor Hospital")
                .email("gestor@hospital.com.br")
                .senhaHash("hash")
                .role(RoleUsuario.ADMIN_EMPRESA)
                .precisaTrocarSenha(false)
                .ativo(true)
                .build();
        AuthenticatedUser authUser = AuthenticatedUser.from(u);
        authenticate(authUser);
        return authUser;
    }

    public static AuthenticatedUser mockOperador(UUID userId, UUID empresaId, UUID setorId) {
        Empresa empresa = Empresa.builder()
                .id(empresaId)
                .nomeFantasia("Hospital Teste")
                .ativo(true)
                .build();
        Setor setor = setorId != null
                ? Setor.builder().id(setorId).empresa(empresa).nome("UTI Adulto").ativo(true).build()
                : null;
        Usuario u = Usuario.builder()
                .id(userId)
                .empresa(empresa)
                .setor(setor)
                .nome("Operador UTI")
                .email("operador@hospital.com.br")
                .senhaHash("hash")
                .role(RoleUsuario.OPERADOR)
                .precisaTrocarSenha(false)
                .ativo(true)
                .build();
        AuthenticatedUser authUser = AuthenticatedUser.from(u);
        authenticate(authUser);
        return authUser;
    }

    private static void authenticate(AuthenticatedUser user) {
        UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(
                user,
                null,
                user.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(token);
    }
}
