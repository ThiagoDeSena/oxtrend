package br.com.oxtrend.api.modules.identidade.entity;

import br.com.oxtrend.api.modules.identidade.enums.SegmentoEmpresa;
import br.com.oxtrend.api.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "empresa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Empresa extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "nome_fantasia", nullable = false, length = 150)
    private String nomeFantasia;

    @Column(name = "razao_social", nullable = false, length = 200)
    private String razaoSocial;

    @Column(name = "cnpj", nullable = false, unique = true, length = 14)
    private String cnpj;

    @Enumerated(EnumType.STRING)
    @Column(name = "segmento", nullable = false, length = 30)
    private SegmentoEmpresa segmento;

    @Builder.Default
    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}
