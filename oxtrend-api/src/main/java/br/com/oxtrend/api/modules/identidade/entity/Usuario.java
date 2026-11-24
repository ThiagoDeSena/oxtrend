package br.com.oxtrend.api.modules.identidade.entity;

import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import br.com.oxtrend.api.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Nullable apenas quando role = SUPER_ADMIN
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    // Nullable = enxerga toda a empresa; Preenchido = restrito ao setor
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "setor_id")
    private Setor setor;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "telefone_e164", length = 16)
    private String telefoneE164;

    @Column(name = "whatsapp_opt_in_em")
    private OffsetDateTime whatsappOptInEm;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private RoleUsuario role = RoleUsuario.OPERADOR;

    @Builder.Default
    @Column(name = "recebe_alertas", nullable = false)
    private boolean recebeAlertas = false;

    @Builder.Default
    @Column(name = "precisa_trocar_senha", nullable = false)
    private boolean precisaTrocarSenha = true;

    @Builder.Default
    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;
}
