package br.com.oxtrend.api.modules.ativos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record DispositivoRequest(
        // Obrigatório apenas para SUPER_ADMIN; ignorado para ADMIN_EMPRESA
        UUID empresaId,

        // Opcional: pode cadastrar o ESP32 em estoque (null) e vincular depois
        UUID pontoMonitoramentoId,

        @NotBlank(message = "MAC Address é obrigatório.")
        @Pattern(
                regexp = "^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$",
                message = "MAC Address deve estar no formato XX:XX:XX:XX:XX:XX."
        )
        String macAddress,

        @Size(max = 30)
        String versaoFirmware
) {
}
