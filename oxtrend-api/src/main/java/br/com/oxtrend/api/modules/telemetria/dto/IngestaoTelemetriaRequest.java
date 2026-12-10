package br.com.oxtrend.api.modules.telemetria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record IngestaoTelemetriaRequest(
        @NotBlank(message = "macAddress é obrigatório.")
        String macAddress,

        @NotNull(message = "pressaoAtualBar é obrigatória.")
        @PositiveOrZero(message = "Pressão não pode ser negativa.")
        BigDecimal pressaoAtualBar,

        BigDecimal temperaturaCelsius,

        BigDecimal bateriaOuTensaoVolts,

        Short rssiDbm,

        // Opcional: se omitido pelo firmware/Lambda, assume o instante do recebimento
        OffsetDateTime timestampLeitura,

        // Opcional: atualiza automaticamente a versão do firmware do dispositivo
        String versaoFirmware
) {
}
