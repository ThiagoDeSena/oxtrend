package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.LoginRequest;
import br.com.oxtrend.api.modules.identidade.dto.LoginResponse;
import br.com.oxtrend.api.modules.identidade.dto.TrocarSenhaRequest;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.AuthenticatedUser;
import br.com.oxtrend.api.security.JwtService;
import br.com.oxtrend.api.security.SecurityTestUtils;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginDeveNormalizarEmailERetornarTokenBearer() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = SecurityTestUtils.mockSuperAdmin(userId);
        SecurityContextHolder.clearContext();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(jwtService.generateToken(principal)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(28800L);

        LoginResponse response = authService.login(new LoginRequest("  ADMIN@OXTREND.COM.BR ", "Senha@123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.usuario().email()).isEqualTo("admin@oxtrend.com.br");
    }

    @Test
    void trocarSenhaDeveBloquearRepeticaoDaSenhaAtual() {
        UUID userId = UUID.randomUUID();
        SecurityTestUtils.mockSuperAdmin(userId);

        Usuario entity = Usuario.builder()
                .id(userId)
                .nome("Super Admin")
                .email("admin@oxtrend.com.br")
                .senhaHash("hash-antigo")
                .role(RoleUsuario.SUPER_ADMIN)
                .precisaTrocarSenha(true)
                .ativo(true)
                .build();

        when(usuarioRepository.findByEmail("admin@oxtrend.com.br")).thenReturn(Optional.of(entity));
        when(passwordEncoder.matches("OxTrend@2026!", "hash-antigo")).thenReturn(true);

        assertThatThrownBy(() -> authService.trocarSenha(new TrocarSenhaRequest("OxTrend@2026!", "OxTrend@2026!")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("diferente da senha atual");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void trocarSenhaDeveDesbloquearPrimeiroAcessoEEmitirNovoToken() {
        UUID userId = UUID.randomUUID();
        SecurityTestUtils.mockSuperAdmin(userId);

        Usuario entity = Usuario.builder()
                .id(userId)
                .nome("Super Admin")
                .email("admin@oxtrend.com.br")
                .senhaHash("hash-antigo")
                .role(RoleUsuario.SUPER_ADMIN)
                .precisaTrocarSenha(true)
                .ativo(true)
                .build();

        when(usuarioRepository.findByEmail("admin@oxtrend.com.br")).thenReturn(Optional.of(entity));
        when(passwordEncoder.matches("OxTrend@2026!", "hash-antigo")).thenReturn(true);
        when(passwordEncoder.encode("NovaSenha@2026!")).thenReturn("hash-novo");
        when(jwtService.generateToken(any(AuthenticatedUser.class))).thenReturn("novo-jwt");
        when(jwtService.getExpirationSeconds()).thenReturn(28800L);

        LoginResponse response = authService.trocarSenha(new TrocarSenhaRequest("OxTrend@2026!", "NovaSenha@2026!"));

        assertThat(entity.isPrecisaTrocarSenha()).isFalse();
        assertThat(entity.getSenhaHash()).isEqualTo("hash-novo");
        assertThat(response.accessToken()).isEqualTo("novo-jwt");
        assertThat(response.usuario().precisaTrocarSenha()).isFalse();
        verify(usuarioRepository).save(entity);
    }
}
