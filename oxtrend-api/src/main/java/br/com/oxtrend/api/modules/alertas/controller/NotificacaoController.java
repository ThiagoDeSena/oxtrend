package br.com.oxtrend.api.modules.alertas.controller;

import br.com.oxtrend.api.config.OpenApiConfig;
import br.com.oxtrend.api.modules.alertas.dto.AlertaIaRequest;
import br.com.oxtrend.api.modules.alertas.dto.ContagemNaoLidasResponse;
import br.com.oxtrend.api.modules.alertas.dto.InboxNotificacaoResponse;
import br.com.oxtrend.api.modules.alertas.dto.NotificacaoResponse;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;
import br.com.oxtrend.api.modules.alertas.service.AlertaMotorService;
import br.com.oxtrend.api.modules.alertas.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
@RequestMapping("/api/v1/alertas")
@RequiredArgsConstructor
@Tag(name = "9. Alertas e Incidentes", description = "Painel de incidentes, sino de notificações do usuário e webhook preditivo da IA")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;
    private final AlertaMotorService alertaMotorService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Listar incidentes do painel", description = "Filtra opcionalmente por status (ABERTO, RECONHECIDO, RESOLVIDO). Respeita isolamento de tenant e setor.")
    public ResponseEntity<List<NotificacaoResponse>> listarIncidentes(
            @RequestParam(required = false) UUID empresaId,
            @RequestParam(required = false) StatusIncidente status
    ) {
        return ResponseEntity.ok(notificacaoService.listarIncidentes(empresaId, status));
    }

    @PatchMapping("/{id}/reconhecer")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Reconhecer incidente", description = "Registra ciência do operador (ABERTO -> RECONHECIDO) com timestamp e auditoria.")
    public ResponseEntity<NotificacaoResponse> reconhecer(@PathVariable UUID id) {
        return ResponseEntity.ok(notificacaoService.reconhecer(id));
    }

    @PatchMapping("/{id}/resolver")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Resolver incidente manualmente", description = "Encerra o incidente (status RESOLVIDO) registrando o operador responsável.")
    public ResponseEntity<NotificacaoResponse> resolver(@PathVariable UUID id) {
        return ResponseEntity.ok(notificacaoService.resolver(id));
    }

    @GetMapping("/inbox")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Listar notificações do sino do usuário logado")
    public ResponseEntity<List<InboxNotificacaoResponse>> listarMinhaInbox() {
        return ResponseEntity.ok(notificacaoService.listarMinhaInbox());
    }

    @GetMapping("/inbox/nao-lidas/contagem")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Contar notificações não lidas (badge do sino)")
    public ResponseEntity<ContagemNaoLidasResponse> contarNaoLidas() {
        return ResponseEntity.ok(notificacaoService.contarNaoLidas());
    }

    @PatchMapping("/inbox/{destinatarioId}/lida")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR')")
    @Operation(summary = "Marcar notificação do sino como lida")
    public ResponseEntity<Void> marcarComoLida(@PathVariable UUID destinatarioId) {
        notificacaoService.marcarComoLida(destinatarioId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/ia")
    @SecurityRequirements(@SecurityRequirement(name = OpenApiConfig.IOT_API_KEY_SCHEME_NAME))
    @Operation(
            summary = "Webhook da IA (Python) — Registrar alerta preditivo/anomalia",
            description = "Autenticado exclusivamente via header X-OxTrend-Api-Key. Abre incidente e notifica os assinantes elegíveis do setor."
    )
    public ResponseEntity<NotificacaoResponse> registrarAlertaIA(@Valid @RequestBody AlertaIaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alertaMotorService.registrarAlertaIA(request));
    }
}
