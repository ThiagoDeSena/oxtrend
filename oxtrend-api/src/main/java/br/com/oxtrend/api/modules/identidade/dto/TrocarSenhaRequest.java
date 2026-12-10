package br.com.oxtrend.api.modules.identidade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrocarSenhaRequest(
        @NotBlank(message = "Senha atual é obrigatória.")
        String senhaAtual,

        @NotBlank(message = "Nova senha é obrigatória.")
        @Size(min = 8, max = 100, message = "A nova senha deve ter entre 8 e 100 caracteres.")
        String novaSenha
) {
}
