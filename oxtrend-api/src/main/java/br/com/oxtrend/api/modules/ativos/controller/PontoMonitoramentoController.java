package br.com.oxtrend.api.modules.ativos.controller;

import br.com.oxtrend.api.modules.ativos.dto.PontoMonitoramentoRequest;
import br.com.oxtrend.api.modules.ativos.dto.PontoMonitoramentoResponse;
import br.com.oxtrend.api.modules.ativos.service.PontoMonitoramentoService;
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
@RequestMapping("/api/v1/pontos-monitoramento")
@RequiredArgsConstructor
@Tag(name = "5. Pontos de Monitoramento", description = "Cadastro de locais físicos monitorados, tipo de gás e limiares de pressão")
public class PontoMonitoramentoController {

    private final PontoMonitoramentoService pontoService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(
            summary = "Cadastrar ponto de monitoramento",
            description = "Valida hierarquia de pressão (normal > alerta > crítica > 0) e vincula o ponto ao setor."
    )
    public ResponseEntity<PontoMonitoramentoResponse> criar(@Valid @RequestBody PontoMonitoramentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pontoService.criar(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(
            summary = "Listar pontos de monitoramento ativos",
            description = "Operadores com setor vinculado visualizam automaticamente apenas os pontos do próprio setor."
    )
    public ResponseEntity<List<PontoMonitoramentoResponse>> listarAtivos(
            @RequestParam(required = false) UUID empresaId,
            @RequestParam(required = false) UUID setorId
    ) {
        return ResponseEntity.ok(pontoService.listarAtivos(empresaId, setorId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Buscar ponto de monitoramento por ID")
    public ResponseEntity<PontoMonitoramentoResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(pontoService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Atualizar dados e limiares de pressão do ponto")
    public ResponseEntity<PontoMonitoramentoResponse> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody PontoMonitoramentoRequest request
    ) {
        return ResponseEntity.ok(pontoService.atualizar(id, request));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Desativar ponto de monitoramento (Soft Delete)")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        pontoService.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
