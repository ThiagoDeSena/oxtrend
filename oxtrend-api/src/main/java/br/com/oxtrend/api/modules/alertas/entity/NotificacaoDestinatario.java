package br.com.oxtrend.api.modules.alertas.entity;

import br.com.oxtrend.api.modules.alertas.enums.CanalNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.StatusEntregaNotificacao;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notificacao_destinatario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificacaoDestinatario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notificacao_id", nullable = false)
    private Notificacao notificacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal", nullable = false, length = 20)
    private CanalNotificacao canal;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status_entrega", nullable = false, length = 20)
    private StatusEntregaNotificacao statusEntrega = StatusEntregaNotificacao.PENDENTE;

    @Column(name = "enviado_em")
    private OffsetDateTime enviadoEm;

    @Column(name = "lido_em")
    private OffsetDateTime lidoEm;

    @Column(name = "erro_detalhe", length = 255)
    private String erroDetalhe;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}