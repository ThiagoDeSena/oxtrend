package br.com.oxtrend.api.config;

import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminSeeder implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${oxtrend.bootstrap.super-admin.enabled:true}")
    private boolean enabled;

    @Value("${oxtrend.bootstrap.super-admin.nome}")
    private String nome;

    @Value("${oxtrend.bootstrap.super-admin.email}")
    private String email;

    @Value("${oxtrend.bootstrap.super-admin.senha}")
    private String senha;

    @Value("${oxtrend.bootstrap.super-admin.precisa-trocar-senha:true}")
    private boolean precisaTrocarSenha;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        String emailNormalizado = email.trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            return;
        }

        Usuario superAdmin = Usuario.builder()
                .empresa(null)
                .setor(null)
                .nome(nome.trim())
                .email(emailNormalizado)
                .senhaHash(passwordEncoder.encode(senha))
                .role(RoleUsuario.SUPER_ADMIN)
                .recebeAlertas(false)
                .precisaTrocarSenha(precisaTrocarSenha)
                .ativo(true)
                .build();

        usuarioRepository.save(superAdmin);
        log.info("Usuário SUPER_ADMIN inicial criado com sucesso: {}", emailNormalizado);
    }
}
