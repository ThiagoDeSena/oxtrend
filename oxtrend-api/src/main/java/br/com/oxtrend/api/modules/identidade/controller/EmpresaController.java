package br.com.oxtrend.api.modules.identidade.controller;

import br.com.oxtrend.api.modules.identidade.dto.EmpresaRequest;
import br.com.oxtrend.api.modules.identidade.dto.EmpresaResponse;
import br.com.oxtrend.api.modules.identidade.service.EmpresaService;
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
@RequestMapping("/api/v1/empresas")
@RequiredArgsConstructor
@Tag(name = "2. Empresas (Tenants)", description = "Gestão de hospitais, indústrias e laboratórios clientes da plataforma")
public class EmpresaController {

    private final EmpresaService empresaService;

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Cadastrar nova empresa (SUPER_ADMIN)", description = "Normaliza o CNPJ (14 dígitos) e cria um novo tenant ativo.")
    public ResponseEntity<EmpresaResponse> criar(@Valid @RequestBody EmpresaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(empresaService.criar(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Listar todas as empresas (SUPER_ADMIN)")
    public ResponseEntity<List<EmpresaResponse>> listarTodas() {
        return ResponseEntity.ok(empresaService.listarTodas());
    }

    @GetMapping("/minha")
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Consultar dados da própria empresa", description = "Identifica o tenant automaticamente pelo token JWT.")
    public ResponseEntity<EmpresaResponse> buscarMinhaEmpresa() {
        return ResponseEntity.ok(empresaService.buscarMinhaEmpresa());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Buscar empresa por ID (SUPER_ADMIN)")
    public ResponseEntity<EmpresaResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(empresaService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Atualizar dados cadastrais da empresa (SUPER_ADMIN)")
    public ResponseEntity<EmpresaResponse> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody EmpresaRequest request
    ) {
        return ResponseEntity.ok(empresaService.atualizar(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Ativar ou suspender empresa (SUPER_ADMIN)", description = "Suspender uma empresa bloqueia imediatamente o acesso de todos os seus usuários.")
    public ResponseEntity<Void> alterarStatus(@PathVariable UUID id, @RequestParam boolean ativo) {
        empresaService.alterarStatus(id, ativo);
        return ResponseEntity.noContent().build();
    }
}
