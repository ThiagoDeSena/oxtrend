package br.com.oxtrend.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TROCAR_SENHA_PATH = "/api/v1/auth/trocar-senha";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // Se já foi autenticado por outro filtro (ex: IotApiKeyFilter), apenas segue
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        String path = request.getRequestURI();

        try {
            Jwt jwt = jwtService.validateAndDecode(token);
            String email = jwt.getSubject();

            AuthenticatedUser user = (AuthenticatedUser) userDetailsService.loadUserByUsername(email);

            if (!user.isEnabled()) {
                SecurityErrorResponseWriter.write(
                        response,
                        HttpStatus.UNAUTHORIZED.value(),
                        "Unauthorized",
                        "Usuário ou empresa encontra-se inativo.",
                        path
                );
                return;
            }

            // Regra de negócio: primeiro acesso bloqueado até trocar a senha temporária
            if (user.isPrecisaTrocarSenha() && !TROCAR_SENHA_PATH.equals(path)) {
                SecurityErrorResponseWriter.write(
                        response,
                        HttpStatus.FORBIDDEN.value(),
                        "Password Change Required",
                        "Troca de senha obrigatória no primeiro acesso antes de utilizar o sistema.",
                        path
                );
                return;
            }

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    user,
                    null,
                    user.getAuthorities()
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            filterChain.doFilter(request, response);

        } catch (JwtException | UsernameNotFoundException ex) {
            SecurityContextHolder.clearContext();
            SecurityErrorResponseWriter.write(
                    response,
                    HttpStatus.UNAUTHORIZED.value(),
                    "Unauthorized",
                    "Token JWT inválido ou expirado.",
                    path
            );
        }
    }
}
