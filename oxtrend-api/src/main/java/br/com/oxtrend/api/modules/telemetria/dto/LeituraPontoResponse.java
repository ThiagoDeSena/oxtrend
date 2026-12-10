package br.com.oxtrend.api.modules.telemetria.dto;

import br.com.oxtrend.api.modules.telemetria.entity.LeituraTelemetria;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record LeituraPontoResponse(
        Long id,
        BigDecimal pressaoAtualBar,
        BigDecimal nivelCalculadoPct,
        BigDecimal temperaturaCelsius,
        BigDecimal bateriaOuTensaoVolts,
        Short rssiDbm,
        OffsetDateTime timestampLeitura
) {
    public static LeituraPontoResponse from(LeituraTelemetria l) {
        return new LeituraPontoResponse(
                l.getId(),
                l.getPressaoAtualBar(),
                l.getNivelCalculadoPct(),
                l.getTemperaturaCelsius(),
                l.getBateriaOuTensaoVolts(),
                l.getRssiDbm(),
                l.getTimestampLeitura()
        );
    }
}
