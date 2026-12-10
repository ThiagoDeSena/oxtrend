package br.com.oxtrend.api.modules.identidade.dto;

import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;

import java.util.UUID;

public record UsuarioResponse(
        UUID id,
        UUID empresaId,
        UUID setorId,
        String setorNome,
        String nome,
        String email,
        String telefoneE164,
        RoleUsuario role,
        boolean recebeAlertas,
        boolean precisaTrocarSenha,
        boolean ativo
) {
    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getEmpresa() != null ? usuario.getEmpresa().getId() : null,
                usuario.getSetor() != null ? usuario.getSetor().getId() : null,
                usuario.getSetor() != null ? usuario.getSetor().getNome() : null,
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefoneE164(),
                usuario.getRole(),
                usuario.isRecebeAlertas(),
                usuario.isPrecisaTrocarSenha(),
                usuario.isAtivo()
        );
    }
}
