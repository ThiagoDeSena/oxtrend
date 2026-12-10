package br.com.oxtrend.api.modules.telemetria.service;

import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.repository.DispositivoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispositivoHeartbeatJobTest {

    @Mock
    private DispositivoRepository dispositivoRepository;

    @InjectMocks
    private DispositivoHeartbeatJob heartbeatJob;

    @Test
    void deveMarcarDispositivosOnlineSemComunicacaoComoOffline() {
        ReflectionTestUtils.setField(heartbeatJob, "offlineTimeoutMinutes", 5L);

        Dispositivo expirado = Dispositivo.builder()
                .id(UUID.randomUUID())
                .macAddress("AA:BB:CC:00:11:22")
                .statusConexao(StatusConexao.ONLINE)
                .ultimaComunicacao(OffsetDateTime.now().minusMinutes(10))
                .ativo(true)
                .build();

        when(dispositivoRepository.findAllByStatusConexaoAndUltimaComunicacaoBefore(eq(StatusConexao.ONLINE), any()))
                .thenReturn(List.of(expirado));

        heartbeatJob.marcarDispositivosInativosComoOffline();

        assertThat(expirado.getStatusConexao()).isEqualTo(StatusConexao.OFFLINE);
        verify(dispositivoRepository).saveAll(List.of(expirado));
    }
}
