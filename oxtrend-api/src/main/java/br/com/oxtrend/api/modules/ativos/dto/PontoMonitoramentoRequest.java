package br.com.oxtrend.api.modules.ativos.dto;

import br.com.oxtrend.api.modules.ativos.enums.TipoGas;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record PontoMonitoramentoRequest(
        // Obrigatório apenas para SUPER_ADMIN; ignorado para ADMIN_EMPRESA
        UUID empresaId,

        @NotNull(message = "Setor é obrigatório.")
        UUID setorId,

        @NotBlank(message = "Nome de identificação é obrigatório.")
        @Size(max = 100)
        String nomeIdentificacao,

        @Size(max = 150)
        String localizacaoEspecifica,

        @NotNull(message = "Tipo de gás é obrigatório.")
        TipoGas tipoGas,

        @NotNull(message = "Capacidade nominal (litros) é obrigatória.")
        @Positive(message = "Capacidade nominal deve ser maior que zero.")
        BigDecimal capacidadeNominalLitros,

        @NotNull(message = "Pressão de trabalho normal (bar) é obrigatória.")
        @Positive(message = "Pressão de trabalho normal deve ser maior que zero.")
        BigDecimal pressaoTrabalhoNormalBar,

        @NotNull(message = "Pressão de alerta (bar) é obrigatória.")
        @Positive(message = "Pressão de alerta deve ser maior que zero.")
        BigDecimal pressaoAlertaBar,

        @NotNull(message = "Pressão crítica (bar) é obrigatória.")
        @Positive(message = "Pressão crítica deve ser maior que zero.")
        BigDecimal pressaoCriticaBar
) {
}
