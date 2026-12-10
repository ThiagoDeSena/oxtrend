package br.com.oxtrend.api.modules.identidade.controller;

import br.com.oxtrend.api.modules.identidade.dto.LoginRequest;
import br.com.oxtrend.api.modules.identidade.dto.LoginResponse;
import br.com.oxtrend.api.modules.identidade.dto.TrocarSenhaRequest;
import br.com.oxtrend.api.modules.identidade.dto.UsuarioAutenticadoResponse;
import br.com.oxtrend.api.modules.identidade.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "1. Autenticação", description = "Login JWT, troca obrigatória de senha no primeiro acesso e dados da sessão")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(
            summary = "Autenticar usuário e gerar token JWT",
            description = "Rota pública. Valida e-mail/senha (BCrypt) e status ativo do usuário e da empresa, devolvendo um Bearer Token HS256."
    )
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/trocar-senha")
    @Operation(
            summary = "Trocar senha do usuário autenticado",
            description = "Libera o acesso completo do usuário quando precisaTrocarSenha=true e emite um novo token JWT atualizado."
    )
    public ResponseEntity<LoginResponse> trocarSenha(@Valid @RequestBody TrocarSenhaRequest request) {
        return ResponseEntity.ok(authService.trocarSenha(request));
    }

    @GetMapping("/me")
    @Operation(
            summary = "Consultar perfil do usuário logado",
            description = "Retorna ID, empresaId (tenant), setorId, perfil (role) e status de troca de senha extraídos do contexto de segurança."
    )
    public ResponseEntity<UsuarioAutenticadoResponse> me() {
        return ResponseEntity.ok(authService.me());
    }
}
