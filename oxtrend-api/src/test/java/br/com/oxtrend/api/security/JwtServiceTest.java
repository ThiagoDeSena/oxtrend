package br.com.oxtrend.api.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "oxtrend-test-jwt-secret-key-with-at-least-32-bytes-hs256";

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveFalharNoBootQuandoSecretTiverMenosDe32Bytes() {
        assertThatThrownBy(() -> new JwtService("chave-curta", 60))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void deveGerarEDecodificarTokenComClaimsMultiTenant() {
        JwtService jwtService = new JwtService(VALID_SECRET, 120);
        UUID userId = UUID.randomUUID();
        UUID empresaId = UUID.randomUUID();
        UUID setorId = UUID.randomUUID();

        AuthenticatedUser operador = SecurityTestUtils.mockOperador(userId, empresaId, setorId);

        String token = jwtService.generateToken(operador);
        Jwt decoded = jwtService.validateAndDecode(token);

        assertThat(decoded.getSubject()).isEqualTo("operador@hospital.com.br");
        assertThat(decoded.getClaimAsString("uid")).isEqualTo(userId.toString());
        assertThat(decoded.getClaimAsString("eid")).isEqualTo(empresaId.toString());
        assertThat(decoded.getClaimAsString("sid")).isEqualTo(setorId.toString());
        assertThat(decoded.getClaimAsString("role")).isEqualTo("OPERADOR");
        assertThat(decoded.getClaimAsBoolean("pwdChange")).isFalse();
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(7200L);
    }

    @Test
    void deveRejeitarTokenAdulterado() {
        JwtService jwtService = new JwtService(VALID_SECRET, 60);
        AuthenticatedUser superAdmin = SecurityTestUtils.mockSuperAdmin(UUID.randomUUID());

        String token = jwtService.generateToken(superAdmin);
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThatThrownBy(() -> jwtService.validateAndDecode(tampered))
                .isInstanceOf(JwtException.class);
    }
}
