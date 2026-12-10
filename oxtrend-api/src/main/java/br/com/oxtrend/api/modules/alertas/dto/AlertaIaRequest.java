package br.com.oxtrend.api.modules.alertas.dto;

import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AlertaIaRequest(
        @NotNull(message = "pontoMonitoramentoId é obrigatório.")
        UUID pontoMonitoramentoId,

        @NotBlank(message = "Título do alerta é obrigatório.")
        @Size(max = 150)
        String titulo,

        @NotBlank(message = "Mensagem do alerta é obrigatória.")
        @Size(max = 500)
        String mensagem,

        @NotNull(message = "Nível de severidade é obrigatório.")
        NivelSeveridade nivelSeveridade,

        BigDecimal pressaoNoMomentoBar,

        OffsetDateTime leituraOrigemEm
) {
}
