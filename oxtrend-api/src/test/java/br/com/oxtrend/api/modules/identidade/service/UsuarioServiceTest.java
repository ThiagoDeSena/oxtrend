package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.UsuarioCreateRequest;
import br.com.oxtrend.api.modules.identidade.dto.UsuarioResponse;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.modules.identidade.repository.SetorRepository;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.SecurityTestUtils;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private SetorRepository setorRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void adminEmpresaNaoPodeCriarSuperAdmin() {
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), UUID.randomUUID());

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                null,
                null,
                "Invasor",
                "invasor@teste.com",
                null,
                "SenhaTemp@123",
                RoleUsuario.SUPER_ADMIN,
                false
        );

        assertThatThrownBy(() -> usuarioService.criar(request))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Apenas SUPER_ADMIN");
    }

    @Test
    void adminEmpresaDeveCriarOperadorComPrecisaTrocarSenhaTrueESetorDoProprioHospital() {
        UUID empresaId = UUID.randomUUID();
        UUID setorId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor setor = Setor.builder().id(setorId).empresa(empresa).nome("UTI Adulto").ativo(true).build();

        when(usuarioRepository.existsByEmail("op@hospital.com")).thenReturn(false);
        when(empresaRepository.findById(empresaId)).thenReturn(Optional.of(empresa));
        when(setorRepository.findByIdAndEmpresaId(setorId, empresaId)).thenReturn(Optional.of(setor));
        when(passwordEncoder.encode("Temp@2026!")).thenReturn("bcrypt-hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        // Envia outro empresaId no payload para testar que é ignorado em favor do TenantContext
        UsuarioCreateRequest request = new UsuarioCreateRequest(
                UUID.randomUUID(),
                setorId,
                " João Operador ",
                " OP@HOSPITAL.COM ",
                "+5585999999999",
                "Temp@2026!",
                RoleUsuario.OPERADOR,
                true
        );

        UsuarioResponse response = usuarioService.criar(request);

        assertThat(response.empresaId()).isEqualTo(empresaId);
        assertThat(response.setorId()).isEqualTo(setorId);
        assertThat(response.setorNome()).isEqualTo("UTI Adulto");
        assertThat(response.email()).isEqualTo("op@hospital.com");
        assertThat(response.precisaTrocarSenha()).isTrue();
        assertThat(response.ativo()).isTrue();
        assertThat(response.recebeAlertas()).isTrue();
    }

    @Test
    void usuarioNaoPodeDesativarASiMesmo() {
        UUID meuId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(meuId, UUID.randomUUID());

        assertThatThrownBy(() -> usuarioService.desativar(meuId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("seu próprio usuário");
    }
}
