package br.com.oxtrend.api.modules.telemetria.repository;

import br.com.oxtrend.api.modules.telemetria.entity.LeituraTelemetria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeituraTelemetriaRepository extends JpaRepository<LeituraTelemetria, Long> {

    // Garante idempotência caso a AWS Lambda reenvie o mesmo pacote MQTT
    boolean existsByDispositivoIdAndTimestampLeitura(UUID dispositivoId, OffsetDateTime timestampLeitura);

    // Última pressão lida (usado nos cards em tempo real do dashboard)
    Optional<LeituraTelemetria> findTopByDispositivoIdOrderByTimestampLeituraDesc(UUID dispositivoId);

    // Série temporal ordenada para gráficos no React e análise da IA em Python
    List<LeituraTelemetria> findAllByDispositivoIdAndTimestampLeituraBetweenOrderByTimestampLeituraAsc(
            UUID dispositivoId,
            OffsetDateTime inicio,
            OffsetDateTime fim
    );
}