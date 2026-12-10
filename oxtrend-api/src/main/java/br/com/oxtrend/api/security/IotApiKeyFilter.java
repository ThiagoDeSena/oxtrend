package br.com.oxtrend.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Component
public class IotApiKeyFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-OxTrend-Api-Key";
    private static final String INGESTAO_PATH = "/api/v1/telemetria/ingestao";
    private static final String IA_TELEMETRIA_PREFIX = "/api/v1/telemetria/ia";
    private static final String IA_ALERTAS_PREFIX = "/api/v1/alertas/ia";

    private final byte[] expectedApiKeyBytes;

    public IotApiKeyFilter(@Value("${oxtrend.security.iot.api-key}") String expectedApiKey) {
        if (expectedApiKey == null || expectedApiKey.isBlank()) {
            throw new IllegalStateException("oxtrend.security.iot.api-key não pode estar vazia.");
        }
        this.expectedApiKeyBytes = expectedApiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();
        if (!isMachineRoute(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String providedKey = request.getHeader(API_KEY_HEADER);
        if (providedKey == null || !isValidKey(providedKey)) {
            SecurityErrorResponseWriter.write(
                    response,
                    HttpStatus.UNAUTHORIZED.value(),
                    "Unauthorized",
                    "API Key IoT/IA ausente ou inválida.",
                    path
            );
            return;
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "oxtrend-iot-service",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_IOT_SERVICE"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    private boolean isMachineRoute(String path) {
        return INGESTAO_PATH.equals(path)
                || IA_TELEMETRIA_PREFIX.equals(path)
                || path.startsWith(IA_TELEMETRIA_PREFIX + "/")
                || IA_ALERTAS_PREFIX.equals(path)
                || path.startsWith(IA_ALERTAS_PREFIX + "/");
    }

    private boolean isValidKey(String providedKey) {
        byte[] providedBytes = providedKey.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedApiKeyBytes, providedBytes);
    }
}
