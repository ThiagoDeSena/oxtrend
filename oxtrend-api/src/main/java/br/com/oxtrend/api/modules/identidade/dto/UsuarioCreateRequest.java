package br.com.oxtrend.api.modules.identidade.dto;

import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UsuarioCreateRequest(
        // Usado apenas por SUPER_ADMIN (deve ser null se role = SUPER_ADMIN)
        UUID empresaId,

        // Opcional: null = enxerga toda a empresa; preenchido = restrito ao setor
        UUID setorId,

        @NotBlank(message = "Nome é obrigatório.")
        @Size(max = 150)
        String nome,

        @NotBlank(message = "E-mail é obrigatório.")
        @Email(message = "Formato de e-mail inválido.")
        @Size(max = 255)
        String email,

        @Size(max = 16, message = "Telefone deve estar no formato E.164 (ex: +5585999999999).")
        String telefoneE164,

        @NotBlank(message = "Senha temporária é obrigatória.")
        @Size(min = 8, max = 100, message = "A senha temporária deve ter entre 8 e 100 caracteres.")
        String senhaTemporaria,

        @NotNull(message = "Perfil (role) é obrigatório.")
        RoleUsuario role,

        boolean recebeAlertas
) {
}
