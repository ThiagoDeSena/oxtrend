package br.com.oxtrend.api.modules.identidade.controller;

import br.com.oxtrend.api.modules.identidade.dto.SetorRequest;
import br.com.oxtrend.api.modules.identidade.dto.SetorResponse;
import br.com.oxtrend.api.modules.identidade.service.SetorService;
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
@RequestMapping("/api/v1/setores")
@RequiredArgsConstructor
@Tag(name = "3. Setores", description = "Gestão de alas hospitalares e setores internos por empresa (Multi-Tenant)")
public class SetorController {

    private final SetorService setorService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(
            summary = "Cadastrar setor",
            description = "SUPER_ADMIN deve informar empresaId no corpo; ADMIN_EMPRESA cria automaticamente dentro do próprio tenant."
    )
    public ResponseEntity<SetorResponse> criar(@Valid @RequestBody SetorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setorService.criar(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(
            summary = "Listar setores ativos",
            description = "SUPER_ADMIN filtra via query param empresaId; usuários do cliente visualizam apenas os setores da própria empresa."
    )
    public ResponseEntity<List<SetorResponse>> listarAtivos(
            @RequestParam(required = false) UUID empresaId
    ) {
        return ResponseEntity.ok(setorService.listarAtivos(empresaId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Atualizar nome e centro de custo do setor")
    public ResponseEntity<SetorResponse> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody SetorRequest request
    ) {
        return ResponseEntity.ok(setorService.atualizar(id, request));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Desativar setor (Soft Delete)", description = "Preserva o histórico de monitoramento e telemetria sem apagar o registro.")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        setorService.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
