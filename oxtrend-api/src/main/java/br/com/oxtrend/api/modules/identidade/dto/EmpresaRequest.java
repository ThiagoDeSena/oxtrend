package br.com.oxtrend.api.modules.identidade.dto;

import br.com.oxtrend.api.modules.identidade.enums.SegmentoEmpresa;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EmpresaRequest(
        @NotBlank(message = "Nome fantasia é obrigatório.")
        @Size(max = 150)
        String nomeFantasia,

        @NotBlank(message = "Razão social é obrigatória.")
        @Size(max = 200)
        String razaoSocial,

        @NotBlank(message = "CNPJ é obrigatório.")
        String cnpj,

        @NotNull(message = "Segmento é obrigatório.")
        SegmentoEmpresa segmento
) {
}
