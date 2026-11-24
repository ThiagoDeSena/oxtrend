package br.com.oxtrend.api.modules.ativos.entity;

import br.com.oxtrend.api.modules.ativos.enums.TipoGas;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ponto_monitoramento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PontoMonitoramento extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setor_id", nullable = false)
    private Setor setor;

    @Column(name = "nome_identificacao", nullable = false, length = 100)
    private String nomeIdentificacao;

    @Column(name = "localizacao_especifica", length = 150)
    private String localizacaoEspecifica;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_gas", nullable = false, length = 40)
    private TipoGas tipoGas;

    @Column(name = "capacidade_nominal_litros", nullable = false, precision = 10, scale = 2)
    private BigDecimal capacidadeNominalLitros;

    @Column(name = "pressao_trabalho_normal_bar", nullable = false, precision = 8, scale = 2)
    private BigDecimal pressaoTrabalhoNormalBar;

    @Column(name = "pressao_alerta_bar", nullable = false, precision = 8, scale = 2)
    private BigDecimal pressaoAlertaBar;

    @Column(name = "pressao_critica_bar", nullable = false, precision = 8, scale = 2)
    private BigDecimal pressaoCriticaBar;

    @Builder.Default
    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}
