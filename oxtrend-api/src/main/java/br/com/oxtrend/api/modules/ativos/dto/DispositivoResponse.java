package br.com.oxtrend.api.modules.ativos.dto;

import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DispositivoResponse(
        UUID id,
        UUID empresaId,
        UUID pontoMonitoramentoId,
        String pontoMonitoramentoNome,
        String macAddress,
        String versaoFirmware,
        StatusConexao statusConexao,
        OffsetDateTime ultimaComunicacao,
        boolean ativo
) {
    public static DispositivoResponse from(Dispositivo dispositivo) {
        return new DispositivoResponse(
                dispositivo.getId(),
                dispositivo.getEmpresa().getId(),
                dispositivo.getPontoMonitoramento() != null ? dispositivo.getPontoMonitoramento().getId() : null,
                dispositivo.getPontoMonitoramento() != null ? dispositivo.getPontoMonitoramento().getNomeIdentificacao() : null,
                dispositivo.getMacAddress(),
                dispositivo.getVersaoFirmware(),
                dispositivo.getStatusConexao(),
                dispositivo.getUltimaComunicacao(),
                dispositivo.isAtivo()
        );
    }
}
