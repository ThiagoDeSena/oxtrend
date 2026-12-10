package br.com.oxtrend.api.modules.alertas.service;

import br.com.oxtrend.api.modules.alertas.dto.AlertaIaRequest;
import br.com.oxtrend.api.modules.alertas.dto.NotificacaoResponse;
import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.entity.NotificacaoDestinatario;
import br.com.oxtrend.api.modules.alertas.enums.CanalNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import br.com.oxtrend.api.modules.alertas.enums.StatusEntregaNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;
import br.com.oxtrend.api.modules.alertas.repository.NotificacaoDestinatarioRepository;
import br.com.oxtrend.api.modules.alertas.repository.NotificacaoRepository;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.event.CilindroTrocadoEvent;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertaMotorService {

    private static final List<StatusIncidente> STATUS_ATIVOS = List.of(
            StatusIncidente.ABERTO,
            StatusIncidente.RECONHECIDO
    );

    private final NotificacaoRepository notificacaoRepository;
    private final NotificacaoDestinatarioRepository destinatarioRepository;
    private final PontoMonitoramentoRepository pontoRepository;
    private final UsuarioRepository usuarioRepository;

    /**
     * Avalia cada leitura ingerida pela AWS Lambda contra os limiares do ponto.
     * Permite escalonar ALERTA -> CRITICO sem bloquear emergências críticas.
     */
    @Transactional
    public Optional<Notificacao> avaliarLeitura(
            PontoMonitoramento ponto,
            BigDecimal pressaoAtualBar,
            OffsetDateTime timestampLeitura
    ) {
        NivelSeveridade severidade;
        String titulo;
        String mensagem;

        if (pressaoAtualBar.compareTo(ponto.getPressaoCriticaBar()) <= 0) {
            severidade = NivelSeveridade.CRITICO;
            titulo = "CRÍTICO: Pressão muito baixa em " + ponto.getNomeIdentificacao();
            mensagem = String.format(
                    Locale.US,
                    "Pressão atingiu %.2f bar (limiar crítico: %.2f bar). Substituição imediata do cilindro recomendada.",
                    pressaoAtualBar, ponto.getPressaoCriticaBar()
            );
        } else if (pressaoAtualBar.compareTo(ponto.getPressaoAlertaBar()) <= 0) {
            severidade = NivelSeveridade.ALERTA;
            titulo = "ALERTA: Pressão baixa em " + ponto.getNomeIdentificacao();
            mensagem = String.format(
                    Locale.US,
                    "Pressão atingiu %.2f bar (limiar de alerta: %.2f bar). Programe a substituição do cilindro.",
                    pressaoAtualBar, ponto.getPressaoAlertaBar()
            );
        } else {
            return Optional.empty();
        }

        return criarIncidenteSeNaoDuplicado(ponto, titulo, mensagem, severidade, pressaoAtualBar, timestampLeitura);
    }

    /**
     * Recebe alertas preditivos ou de anomalia enviados pelo serviço Python de IA.
     */
    @Transactional
    public NotificacaoResponse registrarAlertaIA(AlertaIaRequest request) {
        PontoMonitoramento ponto = pontoRepository.findById(request.pontoMonitoramentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Ponto de monitoramento não encontrado."));

        if (!ponto.isAtivo() || !ponto.getEmpresa().isAtivo()) {
            throw new BusinessRuleException("Não é possível gerar alerta para ponto ou empresa inativa.");
        }

        OffsetDateTime origem = request.leituraOrigemEm() != null
                ? request.leituraOrigemEm()
                : OffsetDateTime.now();

        Notificacao notificacao = criarIncidenteSeNaoDuplicado(
                ponto,
                request.titulo().trim(),
                request.mensagem().trim(),
                request.nivelSeveridade(),
                request.pressaoNoMomentoBar(),
                origem
        ).orElseGet(() -> notificacaoRepository
                .findAllByPontoMonitoramentoIdAndStatusIncidenteIn(ponto.getId(), STATUS_ATIVOS)
                .stream()
                .filter(n -> n.getNivelSeveridade() == request.nivelSeveridade())
                .findFirst()
                .orElseThrow());

        return NotificacaoResponse.from(notificacao);
    }

    /**
     * Escuta o evento publicado por TrocaCilindroService (módulo ativos) sem quebrar
     * a dependência unidirecional. Resolve incidentes abertos se o novo cilindro estiver cheio.
     */
    @EventListener
    @Transactional
    public void aoTrocarCilindro(CilindroTrocadoEvent event) {
        if (event.pressaoInicialMedidaBar().compareTo(event.pressaoAlertaBar()) <= 0) {
            return;
        }

        List<Notificacao> abertas = notificacaoRepository.findAllByPontoMonitoramentoIdAndStatusIncidenteIn(
                event.pontoMonitoramentoId(),
                STATUS_ATIVOS
        );

        if (abertas.isEmpty()) {
            return;
        }

        Usuario operador = usuarioRepository.findById(event.trocadoPorUsuarioId()).orElse(null);
        OffsetDateTime agora = OffsetDateTime.now();

        for (Notificacao notificacao : abertas) {
            notificacao.setStatusIncidente(StatusIncidente.RESOLVIDO);
            notificacao.setResolvidoPorUsuario(operador);
            notificacao.setResolvidoEm(agora);
        }

        notificacaoRepository.saveAll(abertas);
        log.info("Auto-resolvidos {} incidente(s) no ponto {} após troca de cilindro.",
                abertas.size(), event.pontoMonitoramentoId());
    }

    private Optional<Notificacao> criarIncidenteSeNaoDuplicado(
            PontoMonitoramento ponto,
            String titulo,
            String mensagem,
            NivelSeveridade severidade,
            BigDecimal pressaoBar,
            OffsetDateTime leituraOrigemEm
    ) {
        boolean jaExiste = notificacaoRepository.existsByPontoMonitoramentoIdAndNivelSeveridadeAndStatusIncidenteIn(
                ponto.getId(),
                severidade,
                STATUS_ATIVOS
        );

        if (jaExiste) {
            return Optional.empty();
        }

        Notificacao notificacao = Notificacao.builder()
                .empresa(ponto.getEmpresa())
                .pontoMonitoramento(ponto)
                .titulo(limitarTamanho(titulo, 150))
                .mensagem(limitarTamanho(mensagem, 500))
                .nivelSeveridade(severidade)
                .statusIncidente(StatusIncidente.ABERTO)
                .pressaoNoMomentoBar(pressaoBar)
                .leituraOrigemEm(leituraOrigemEm)
                .build();

        Notificacao salva = notificacaoRepository.saveAndFlush(notificacao);
        distribuirParaAssinantes(salva, ponto);

        log.warn("Novo incidente {} aberto no ponto {}: {}", severidade, ponto.getNomeIdentificacao(), titulo);
        return Optional.of(salva);
    }

    private void distribuirParaAssinantes(Notificacao notificacao, PontoMonitoramento ponto) {
        List<Usuario> assinantes = usuarioRepository.findAssinantesElegiveisParaPonto(
                ponto.getEmpresa().getId(),
                ponto.getSetor().getId()
        );

        if (assinantes.isEmpty()) {
            return;
        }

        OffsetDateTime agora = OffsetDateTime.now();
        List<NotificacaoDestinatario> entregas = assinantes.stream()
                .map(usuario -> NotificacaoDestinatario.builder()
                        .notificacao(notificacao)
                        .usuario(usuario)
                        .canal(CanalNotificacao.SISTEMA)
                        .statusEntrega(StatusEntregaNotificacao.ENVIADO)
                        .enviadoEm(agora)
                        .build())
                .toList();

        destinatarioRepository.saveAll(entregas);
    }

    private String limitarTamanho(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
