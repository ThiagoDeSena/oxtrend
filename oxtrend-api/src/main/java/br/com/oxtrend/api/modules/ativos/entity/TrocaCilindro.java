package br.com.oxtrend.api.modules.ativos.entity;

import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "troca_cilindro")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrocaCilindro {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ponto_monitoramento_id", nullable = false)
    private PontoMonitoramento pontoMonitoramento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trocado_por_usuario_id")
    private Usuario trocadoPorUsuario;

    @Column(name = "numero_serie_cilindro", nullable = false, length = 50)
    private String numeroSerieCilindro;

    @Column(name = "fornecedor_gas", length = 100)
    private String fornecedorGas;

    @Column(name = "data_validade_teste_hidrostatico")
    private LocalDate dataValidadeTesteHidrostatico;

    @Column(name = "pressao_inicial_medida_bar", nullable = false, precision = 8, scale = 2)
    private BigDecimal pressaoInicialMedidaBar;

    @Column(name = "pressao_final_retirada_bar", precision = 8, scale = 2)
    private BigDecimal pressaoFinalRetiradaBar;

    @Column(name = "data_instalacao", nullable = false)
    private OffsetDateTime dataInstalacao;

    @Column(name = "data_retirada")
    private OffsetDateTime dataRetirada;

    @Column(name = "observacoes", columnDefinition = "TEXT")
    private String observacoes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    private void prePersist() {
        if (this.dataInstalacao == null) {
            this.dataInstalacao = OffsetDateTime.now();
        }
    }
}