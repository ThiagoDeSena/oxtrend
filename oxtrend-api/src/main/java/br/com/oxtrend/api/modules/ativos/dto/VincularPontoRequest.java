package br.com.oxtrend.api.modules.ativos.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VincularPontoRequest(
        @NotNull(message = "pontoMonitoramentoId é obrigatório.")
        UUID pontoMonitoramentoId
) {
}
