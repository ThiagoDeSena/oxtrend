package br.com.oxtrend.api.modules.identidade.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UsuarioAutenticadoResponse usuario
) {
    public static LoginResponse bearer(String token, long expiresInSeconds, UsuarioAutenticadoResponse usuario) {
        return new LoginResponse(token, "Bearer", expiresInSeconds, usuario);
    }
}
