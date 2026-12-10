package br.com.oxtrend.api.modules.telemetria.controller;

import br.com.oxtrend.api.config.OpenApiConfig;
import br.com.oxtrend.api.modules.telemetria.dto.*;
import br.com.oxtrend.api.modules.telemetria.service.TelemetriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/telemetria")
@RequiredArgsConstructor
@Tag(name = "8. Telemetria IoT e IA", description = "Webhook de ingestão AWS Lambda, dashboard em tempo real, gráficos históricos e datasets para IA")
public class TelemetriaController {

    private final TelemetriaService telemetriaService;

    @PostMapping("/ingestao")
    @SecurityRequirements(@SecurityRequirement(name = OpenApiConfig.IOT_API_KEY_SCHEME_NAME))
    @Operation(
            summary = "Webhook AWS Lambda — Ingerir leitura de telemetria",
            description = "Autenticado exclusivamente via header X-OxTrend-Api-Key. Idempotente por (dispositivo, timestamp), calcula nível %, atualiza status ONLINE e avalia alertas."
    )
    public ResponseEntity<IngestaoTelemetriaResponse> ingerir(@Valid @RequestBody IngestaoTelemetriaRequest request) {
        try {
            IngestaoTelemetriaResponse response = telemetriaService.ingerir(request);
            HttpStatus status = response.duplicada() ? HttpStatus.OK : HttpStatus.CREATED;
            return ResponseEntity.status(status).body(response);
        } catch (DataIntegrityViolationException ex) {
            String cause = ex.getMostSpecificCause().getMessage();
            if (cause != null && cause.contains("uq_telemetria_dispositivo_tempo")) {
                log.debug("Colisão concorrente de pacote idempotente para MAC {}", request.macAddress());
                return ResponseEntity.ok(new IngestaoTelemetriaResponse(
                        null, null, null,
                        request.pressaoAtualBar(), null, request.timestampLeitura(),
                        true, false
                ));
            }
            throw ex;
        }
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(
            summary = "Listar cards em tempo real do Dashboard",
            description = "Retorna todos os pontos ativos visíveis ao usuário com status do hardware, última leitura e status operacional (NORMAL, ALERTA, CRITICO, SEM_DADOS)."
    )
    public ResponseEntity<List<DashboardPontoCardResponse>> listarDashboard(
            @RequestParam(required = false) UUID empresaId,
            @RequestParam(required = false) UUID setorId
    ) {
        return ResponseEntity.ok(telemetriaService.listarDashboard(empresaId, setorId));
    }

    @GetMapping("/pontos/{pontoMonitoramentoId}/serie-temporal")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(
            summary = "Consultar série temporal para gráficos",
            description = "Retorna limiares do ponto e leituras ordenadas cronologicamente. Padrão: últimas 24h (limite máximo: 7 dias)."
    )
    public ResponseEntity<SerieTemporalResponse> buscarSerieTemporal(
            @PathVariable UUID pontoMonitoramentoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fim
    ) {
        return ResponseEntity.ok(telemetriaService.buscarSerieTemporal(pontoMonitoramentoId, inicio, fim));
    }

    @GetMapping("/ia/pontos-ativos")
    @SecurityRequirements(@SecurityRequirement(name = OpenApiConfig.IOT_API_KEY_SCHEME_NAME))
    @Operation(
            summary = "IA (Python) — Listar pontos ativos com dispositivo vinculado",
            description = "Autenticado via X-OxTrend-Api-Key. Permite ao worker de IA descobrir todos os cilindros monitorados na plataforma."
    )
    public ResponseEntity<List<IaPontoResumoResponse>> listarPontosAtivosParaIA() {
        return ResponseEntity.ok(telemetriaService.listarPontosAtivosParaIA());
    }

    @GetMapping("/ia/pontos/{pontoMonitoramentoId}/dataset")
    @SecurityRequirements(@SecurityRequirement(name = OpenApiConfig.IOT_API_KEY_SCHEME_NAME))
    @Operation(
            summary = "IA (Python) — Extrair dataset de telemetria + cilindro ativo",
            description = "Autenticado via X-OxTrend-Api-Key. Retorna limiares, dados do cilindro atual e série temporal ordenada (padrão: últimas 72h, máximo: 720h)."
    )
    public ResponseEntity<IaDatasetResponse> buscarDatasetParaIA(
            @PathVariable UUID pontoMonitoramentoId,
            @RequestParam(defaultValue = "72") int horas
    ) {
        return ResponseEntity.ok(telemetriaService.buscarDatasetParaIA(pontoMonitoramentoId, horas));
    }
}
