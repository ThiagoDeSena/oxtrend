package br.com.oxtrend.api.modules.identidade.dto;

import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import br.com.oxtrend.api.security.AuthenticatedUser;

import java.util.UUID;

public record UsuarioAutenticadoResponse(
        UUID id,
        UUID empresaId,
        UUID setorId,
        String nome,
        String email,
        RoleUsuario role,
        boolean precisaTrocarSenha
) {
    public static UsuarioAutenticadoResponse from(AuthenticatedUser user) {
        return new UsuarioAutenticadoResponse(
                user.getId(),
                user.getEmpresaId(),
                user.getSetorId(),
                user.getNome(),
                user.getEmail(),
                user.getRole(),
                user.isPrecisaTrocarSenha()
        );
    }
}
