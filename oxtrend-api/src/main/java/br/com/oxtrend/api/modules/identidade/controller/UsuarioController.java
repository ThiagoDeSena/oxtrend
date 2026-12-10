package br.com.oxtrend.api.modules.identidade.controller;

import br.com.oxtrend.api.modules.identidade.dto.UsuarioCreateRequest;
import br.com.oxtrend.api.modules.identidade.dto.UsuarioResponse;
import br.com.oxtrend.api.modules.identidade.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "4. Usuários", description = "Gestão de acessos, perfis (RBAC) e assinatura de alertas")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(
            summary = "Cadastrar usuário com senha temporária",
            description = "Todo usuário nasce com precisaTrocarSenha=true. Apenas SUPER_ADMIN pode criar outro SUPER_ADMIN."
    )
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criar(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Listar usuários ativos da empresa")
    public ResponseEntity<List<UsuarioResponse>> listarAtivos(
            @RequestParam(required = false) UUID empresaId
    ) {
        return ResponseEntity.ok(usuarioService.listarAtivos(empresaId));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Desativar usuário (Soft Delete)", description = "Revoga imediatamente o acesso do usuário à API.")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        usuarioService.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
