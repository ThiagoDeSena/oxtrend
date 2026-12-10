package br.com.oxtrend.api.modules.identidade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SetorRequest(
        // Obrigatório apenas quando chamado por SUPER_ADMIN; ignorado para ADMIN_EMPRESA
        UUID empresaId,

        @NotBlank(message = "Nome do setor é obrigatório.")
        @Size(max = 100)
        String nome,

        @Size(max = 50)
        String centroDeCusto
) {
}
