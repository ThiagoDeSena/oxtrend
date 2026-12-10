package br.com.oxtrend.api.modules.identidade.controller;

import br.com.oxtrend.api.modules.identidade.dto.SetorRequest;
import br.com.oxtrend.api.modules.identidade.dto.SetorResponse;
import br.com.oxtrend.api.modules.identidade.service.SetorService;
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
public class SetorController {

    private final SetorService setorService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    public ResponseEntity<SetorResponse> criar(@Valid @RequestBody SetorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setorService.criar(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    public ResponseEntity<List<SetorResponse>> listarAtivos(
            @RequestParam(required = false) UUID empresaId
    ) {
        return ResponseEntity.ok(setorService.listarAtivos(empresaId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    public ResponseEntity<SetorResponse> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody SetorRequest request
    ) {
        return ResponseEntity.ok(setorService.atualizar(id, request));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        setorService.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
