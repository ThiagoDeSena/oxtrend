package br.com.oxtrend.api.modules.telemetria.entity;

import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "leitura_telemetria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeituraTelemetria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispositivo_id", nullable = false)
    private Dispositivo dispositivo;

    @Column(name = "pressao_atual_bar", nullable = false, precision = 8, scale = 2)
    private BigDecimal pressaoAtualBar;

    @Column(name = "nivel_calculado_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal nivelCalculadoPct;

    @Column(name = "temperatura_celsius", precision = 5, scale = 2)
    private BigDecimal temperaturaCelsius;

    @Column(name = "bateria_ou_tensao_volts", precision = 5, scale = 2)
    private BigDecimal bateriaOuTensaoVolts;

    @Column(name = "rssi_dbm")
    private Short rssiDbm;

    @Column(name = "timestamp_leitura", nullable = false)
    private OffsetDateTime timestampLeitura;
}