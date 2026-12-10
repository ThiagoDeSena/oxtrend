package br.com.oxtrend.api.modules.telemetria.service;

import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.repository.DispositivoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DispositivoHeartbeatJob {

    private final DispositivoRepository dispositivoRepository;

    @Value("${oxtrend.iot.offline-timeout-minutes:5}")
    private long offlineTimeoutMinutes;

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void marcarDispositivosInativosComoOffline() {
        OffsetDateTime limite = OffsetDateTime.now().minusMinutes(offlineTimeoutMinutes);

        List<Dispositivo> expirados = dispositivoRepository
                .findAllByStatusConexaoAndUltimaComunicacaoBefore(StatusConexao.ONLINE, limite);

        if (expirados.isEmpty()) {
            return;
        }

        for (Dispositivo dispositivo : expirados) {
            dispositivo.setStatusConexao(StatusConexao.OFFLINE);
        }

        dispositivoRepository.saveAll(expirados);
        log.warn("Heartbeat IoT: {} dispositivo(s) marcado(s) como OFFLINE (sem comunicação há mais de {} min).",
                expirados.size(), offlineTimeoutMinutes);
    }
}
