package br.com.oxtrend.api.modules.ativos.controller;

import br.com.oxtrend.api.modules.ativos.dto.DispositivoRequest;
import br.com.oxtrend.api.modules.ativos.dto.DispositivoResponse;
import br.com.oxtrend.api.modules.ativos.dto.VincularPontoRequest;
import br.com.oxtrend.api.modules.ativos.service.DispositivoService;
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
@RequestMapping("/api/v1/dispositivos")
@RequiredArgsConstructor
@Tag(name = "6. Dispositivos IoT (ESP32)", description = "Gestão de placas WT32-ETH01/ESP32, MAC Address e vínculo 1:1 com pontos monitorados")
public class DispositivoController {

    private final DispositivoService dispositivoService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(
            summary = "Cadastrar dispositivo IoT (ESP32/WT32-ETH01)",
            description = "Normaliza o MAC Address para maiúsculas. O pontoMonitoramentoId é opcional (permite cadastrar em estoque)."
    )
    public ResponseEntity<DispositivoResponse> criar(@Valid @RequestBody DispositivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dispositivoService.criar(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Listar dispositivos ativos da empresa")
    public ResponseEntity<List<DispositivoResponse>> listarAtivos(
            @RequestParam(required = false) UUID empresaId
    ) {
        return ResponseEntity.ok(dispositivoService.listarAtivos(empresaId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Buscar dispositivo por ID")
    public ResponseEntity<DispositivoResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(dispositivoService.buscarPorId(id));
    }

    @PatchMapping("/{id}/vincular")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Vincular dispositivo a um ponto de monitoramento", description = "Garante relação 1:1 dentro do mesmo tenant.")
    public ResponseEntity<DispositivoResponse> vincularPonto(
            @PathVariable UUID id,
            @Valid @RequestBody VincularPontoRequest request
    ) {
        return ResponseEntity.ok(dispositivoService.vincularPonto(id, request.pontoMonitoramentoId()));
    }

    @PatchMapping("/{id}/desvincular")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Desvincular dispositivo do ponto atual (mover para estoque)")
    public ResponseEntity<DispositivoResponse> desvincularPonto(@PathVariable UUID id) {
        return ResponseEntity.ok(dispositivoService.desvincularPonto(id));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA')")
    @Operation(summary = "Desativar dispositivo", description = "Marca como OFFLINE e libera o ponto de monitoramento para substituição de hardware.")
    public ResponseEntity<Void> desativar(@PathVariable UUID id) {
        dispositivoService.desativar(id);
        return ResponseEntity.noContent().build();
    }
}
