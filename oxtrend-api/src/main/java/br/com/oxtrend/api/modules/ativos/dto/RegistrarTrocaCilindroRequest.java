package br.com.oxtrend.api.modules.ativos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RegistrarTrocaCilindroRequest(
        @NotNull(message = "pontoMonitoramentoId é obrigatório.")
        UUID pontoMonitoramentoId,

        @NotBlank(message = "Número de série do cilindro é obrigatório.")
        @Size(max = 50)
        String numeroSerieCilindro,

        @Size(max = 100)
        String fornecedorGas,

        LocalDate dataValidadeTesteHidrostatico,

        @NotNull(message = "Pressão inicial medida (bar) é obrigatória.")
        @Positive(message = "Pressão inicial medida deve ser maior que zero.")
        BigDecimal pressaoInicialMedidaBar,

        // Opcional: pressão residual do botijão que está saindo (usado pela IA para auditoria de consumo)
        @PositiveOrZero(message = "Pressão final de retirada não pode ser negativa.")
        BigDecimal pressaoFinalRetiradaBar,

        // Opcional: se omitido, o sistema assume o instante atual (NOW)
        OffsetDateTime dataInstalacao,

        String observacoes
) {
}
