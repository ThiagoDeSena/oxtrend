package br.com.oxtrend.api.modules.alertas.entity;

import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notificacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ponto_monitoramento_id", nullable = false)
    private PontoMonitoramento pontoMonitoramento;

    @Column(name = "titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "mensagem", nullable = false, length = 500)
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_severidade", nullable = false, length = 20)
    private NivelSeveridade nivelSeveridade;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status_incidente", nullable = false, length = 20)
    private StatusIncidente statusIncidente = StatusIncidente.ABERTO;

    @Column(name = "pressao_no_momento_bar", precision = 8, scale = 2)
    private BigDecimal pressaoNoMomentoBar;

    @Column(name = "leitura_origem_em")
    private OffsetDateTime leituraOrigemEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reconhecido_por_usuario_id")
    private Usuario reconhecidoPorUsuario;

    @Column(name = "reconhecido_em")
    private OffsetDateTime reconhecidoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolvido_por_usuario_id")
    private Usuario resolvidoPorUsuario;

    @Column(name = "resolvido_em")
    private OffsetDateTime resolvidoEm;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}