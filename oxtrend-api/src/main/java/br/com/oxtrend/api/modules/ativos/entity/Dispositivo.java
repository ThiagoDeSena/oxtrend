package br.com.oxtrend.api.modules.ativos.entity;

import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "dispositivo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Dispositivo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    // Relação 1:1 (pode ser null quando o ESP32 está em estoque)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ponto_monitoramento_id", unique = true)
    private PontoMonitoramento pontoMonitoramento;

    @Column(name = "mac_address", nullable = false, unique = true, length = 17)
    private String macAddress;

    @Column(name = "versao_firmware", length = 30)
    private String versaoFirmware;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status_conexao", nullable = false, length = 20)
    private StatusConexao statusConexao = StatusConexao.OFFLINE;

    @Column(name = "ultima_comunicacao")
    private OffsetDateTime ultimaComunicacao;

    @Builder.Default
    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}