package br.com.oxtrend.api.modules.identidade.controller;

import br.com.oxtrend.api.modules.identidade.dto.LoginRequest;
import br.com.oxtrend.api.modules.identidade.dto.LoginResponse;
import br.com.oxtrend.api.modules.identidade.dto.TrocarSenhaRequest;
import br.com.oxtrend.api.modules.identidade.dto.UsuarioAutenticadoResponse;
import br.com.oxtrend.api.modules.identidade.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/trocar-senha")
    public ResponseEntity<LoginResponse> trocarSenha(@Valid @RequestBody TrocarSenhaRequest request) {
        return ResponseEntity.ok(authService.trocarSenha(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioAutenticadoResponse> me() {
        return ResponseEntity.ok(authService.me());
    }
}
