package br.com.oxtrend.api.modules.ativos.controller;

import br.com.oxtrend.api.modules.ativos.dto.RegistrarTrocaCilindroRequest;
import br.com.oxtrend.api.modules.ativos.dto.TrocaCilindroResponse;
import br.com.oxtrend.api.modules.ativos.service.TrocaCilindroService;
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
@RequestMapping("/api/v1/trocas-cilindro")
@RequiredArgsConstructor
@Tag(name = "7. Trocas de Cilindro", description = "Registro de instalação/retirada de botijões físicos para auditoria e calibração da IA")
public class TrocaCilindroController {

    private final TrocaCilindroService trocaService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(
            summary = "Registrar troca de cilindro",
            description = "Encerra automaticamente o cilindro ativo anterior (se existir), registra o novo botijão e dispara evento para resolução de alertas."
    )
    public ResponseEntity<TrocaCilindroResponse> registrarTroca(@Valid @RequestBody RegistrarTrocaCilindroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(trocaService.registrarTroca(request));
    }

    @GetMapping("/ponto/{pontoMonitoramentoId}/atual")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Consultar cilindro atualmente conectado ao ponto")
    public ResponseEntity<TrocaCilindroResponse> buscarCilindroAtual(@PathVariable UUID pontoMonitoramentoId) {
        return ResponseEntity.ok(trocaService.buscarCilindroAtual(pontoMonitoramentoId));
    }

    @GetMapping("/ponto/{pontoMonitoramentoId}/historico")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Listar histórico cronológico de trocas do ponto")
    public ResponseEntity<List<TrocaCilindroResponse>> listarHistorico(@PathVariable UUID pontoMonitoramentoId) {
        return ResponseEntity.ok(trocaService.listarHistoricoPorPonto(pontoMonitoramentoId));
    }
}
