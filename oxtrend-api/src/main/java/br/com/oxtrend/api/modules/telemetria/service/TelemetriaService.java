package br.com.oxtrend.api.modules.telemetria.service;

import br.com.oxtrend.api.modules.alertas.service.AlertaMotorService;
import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.entity.TrocaCilindro;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.repository.DispositivoRepository;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.ativos.repository.TrocaCilindroRepository;
import br.com.oxtrend.api.modules.telemetria.dto.*;
import br.com.oxtrend.api.modules.telemetria.entity.LeituraTelemetria;
import br.com.oxtrend.api.modules.telemetria.repository.LeituraTelemetriaRepository;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetriaService {

    private static final BigDecimal CEM = new BigDecimal("100.00");
    private static final long MAX_DIAS_CONSULTA_WEB = 7L;
    private static final int MAX_HORAS_DATASET_IA = 720; // até 30 dias para modelos de IA
    private static final Pattern MAC_HEX_12_PATTERN = Pattern.compile("^[0-9A-F]{12}$");
    private static final Pattern MAC_COLON_PATTERN = Pattern.compile("^([0-9A-F]{2}:){5}[0-9A-F]{2}$");

    private final DispositivoRepository dispositivoRepository;
    private final PontoMonitoramentoRepository pontoRepository;
    private final TrocaCilindroRepository trocaCilindroRepository;
    private final LeituraTelemetriaRepository leituraRepository;
    private final AlertaMotorService alertaMotorService;

    /**
     * Hot path da ingestão IoT (chamado pela AWS Lambda).
     */
    @Transactional
    public IngestaoTelemetriaResponse ingerir(IngestaoTelemetriaRequest request) {
        String macNormalizado = normalizarMacAddress(request.macAddress());

        Dispositivo dispositivo = dispositivoRepository.findByMacAddress(macNormalizado)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Dispositivo não cadastrado para o MAC Address: " + macNormalizado));

        if (!dispositivo.isAtivo() || !dispositivo.getEmpresa().isAtivo()) {
            throw new BusinessRuleException("Dispositivo ou empresa encontra-se inativo.");
        }

        PontoMonitoramento ponto = dispositivo.getPontoMonitoramento();
        if (ponto == null || !ponto.isAtivo()) {
            throw new BusinessRuleException("Dispositivo não está vinculado a um ponto de monitoramento ativo.");
        }

        OffsetDateTime timestamp = request.timestampLeitura() != null
                ? request.timestampLeitura()
                : OffsetDateTime.now();

        // Idempotência: evita duplicar pacotes MQTT reenviados pela AWS Lambda
        if (leituraRepository.existsByDispositivoIdAndTimestampLeitura(dispositivo.getId(), timestamp)) {
            log.debug("Leitura duplicada ignorada para MAC {} em {}", macNormalizado, timestamp);
            return new IngestaoTelemetriaResponse(
                    null,
                    dispositivo.getId(),
                    ponto.getId(),
                    request.pressaoAtualBar(),
                    calcularNivelPercentual(request.pressaoAtualBar(), ponto.getPressaoTrabalhoNormalBar()),
                    timestamp,
                    true,
                    false
            );
        }

        BigDecimal nivelPct = calcularNivelPercentual(
                request.pressaoAtualBar(),
                ponto.getPressaoTrabalhoNormalBar()
        );

        LeituraTelemetria leitura = LeituraTelemetria.builder()
                .dispositivo(dispositivo)
                .pressaoAtualBar(request.pressaoAtualBar())
                .nivelCalculadoPct(nivelPct)
                .temperaturaCelsius(request.temperaturaCelsius())
                .bateriaOuTensaoVolts(request.bateriaOuTensaoVolts())
                .rssiDbm(request.rssiDbm())
                .timestampLeitura(timestamp)
                .build();

        LeituraTelemetria salva = leituraRepository.saveAndFlush(leitura);

        // Atualiza heartbeat e status ONLINE do hardware
        dispositivo.setStatusConexao(StatusConexao.ONLINE);
        if (dispositivo.getUltimaComunicacao() == null || timestamp.isAfter(dispositivo.getUltimaComunicacao())) {
            dispositivo.setUltimaComunicacao(timestamp);
        }
        if (request.versaoFirmware() != null && !request.versaoFirmware().isBlank()) {
            dispositivo.setVersaoFirmware(request.versaoFirmware().trim());
        }
        dispositivoRepository.save(dispositivo);

        // Dispara avaliação de limiares no motor de alertas
        boolean alertaGerado = alertaMotorService
                .avaliarLeitura(ponto, salva.getPressaoAtualBar(), salva.getTimestampLeitura())
                .isPresent();

        return new IngestaoTelemetriaResponse(
                salva.getId(),
                dispositivo.getId(),
                ponto.getId(),
                salva.getPressaoAtualBar(),
                salva.getNivelCalculadoPct(),
                salva.getTimestampLeitura(),
                false,
                alertaGerado
        );
    }

    /**
     * Alimenta os cards em tempo real do Dashboard React em 1 única chamada HTTP.
     */
    @Transactional(readOnly = true)
    public List<DashboardPontoCardResponse> listarDashboard(UUID empresaIdParam, UUID setorIdParam) {
        UUID empresaId = resolverEmpresaId(empresaIdParam);
        UUID setorUsuario = TenantContext.getSetorId();
        UUID setorEfetivo = setorUsuario != null ? setorUsuario : setorIdParam;

        List<PontoMonitoramento> pontos = setorEfetivo != null
                ? pontoRepository.findAllByEmpresaIdAndSetorIdAndAtivoTrue(empresaId, setorEfetivo)
                : pontoRepository.findAllByEmpresaIdAndAtivoTrue(empresaId);

        Map<UUID, Dispositivo> dispositivoPorPonto = dispositivoRepository
                .findAllByEmpresaIdAndAtivoTrue(empresaId)
                .stream()
                .filter(d -> d.getPontoMonitoramento() != null)
                .collect(Collectors.toMap(
                        d -> d.getPontoMonitoramento().getId(),
                        Function.identity(),
                        (a, b) -> a
                ));

        List<DashboardPontoCardResponse> cards = new ArrayList<>(pontos.size());

        for (PontoMonitoramento ponto : pontos) {
            Dispositivo disp = dispositivoPorPonto.get(ponto.getId());
            LeituraTelemetria ultima = disp != null
                    ? leituraRepository.findTopByDispositivoIdOrderByTimestampLeituraDesc(disp.getId()).orElse(null)
                    : null;

            String statusOperacional = calcularStatusOperacional(ponto, ultima);

            cards.add(new DashboardPontoCardResponse(
                    ponto.getId(),
                    ponto.getNomeIdentificacao(),
                    ponto.getLocalizacaoEspecifica(),
                    ponto.getSetor().getId(),
                    ponto.getSetor().getNome(),
                    ponto.getTipoGas(),
                    ponto.getCapacidadeNominalLitros(),
                    ponto.getPressaoTrabalhoNormalBar(),
                    ponto.getPressaoAlertaBar(),
                    ponto.getPressaoCriticaBar(),
                    disp != null ? disp.getId() : null,
                    disp != null ? disp.getMacAddress() : null,
                    disp != null ? disp.getStatusConexao() : null,
                    disp != null ? disp.getUltimaComunicacao() : null,
                    ultima != null ? ultima.getPressaoAtualBar() : null,
                    ultima != null ? ultima.getNivelCalculadoPct() : null,
                    ultima != null ? ultima.getTemperaturaCelsius() : null,
                    ultima != null ? ultima.getBateriaOuTensaoVolts() : null,
                    ultima != null ? ultima.getRssiDbm() : null,
                    ultima != null ? ultima.getTimestampLeitura() : null,
                    statusOperacional
            ));
        }

        return cards;
    }

    /**
     * Série temporal para gráficos no React (trava de segurança de 7 dias).
     */
    @Transactional(readOnly = true)
    public SerieTemporalResponse buscarSerieTemporal(
            UUID pontoMonitoramentoId,
            OffsetDateTime inicioParam,
            OffsetDateTime fimParam
    ) {
        PontoMonitoramento ponto = buscarPontoComEscopo(pontoMonitoramentoId);

        OffsetDateTime fim = fimParam != null ? fimParam : OffsetDateTime.now();
        OffsetDateTime inicio = inicioParam != null ? inicioParam : fim.minusHours(24);

        if (inicio.isAfter(fim)) {
            throw new BusinessRuleException("A data/hora de início não pode ser posterior à data/hora de fim.");
        }
        if (Duration.between(inicio, fim).toDays() > MAX_DIAS_CONSULTA_WEB) {
            throw new BusinessRuleException("O intervalo máximo por consulta de gráfico é de 7 dias.");
        }

        List<LeituraPontoResponse> leituras = dispositivoRepository
                .findByPontoMonitoramentoId(ponto.getId())
                .map(disp -> leituraRepository
                        .findAllByDispositivoIdAndTimestampLeituraBetweenOrderByTimestampLeituraAsc(
                                disp.getId(), inicio, fim)
                        .stream()
                        .map(LeituraPontoResponse::from)
                        .toList())
                .orElse(List.of());

        return new SerieTemporalResponse(
                ponto.getId(),
                ponto.getNomeIdentificacao(),
                ponto.getSetor().getNome(),
                ponto.getTipoGas(),
                ponto.getCapacidadeNominalLitros(),
                ponto.getPressaoTrabalhoNormalBar(),
                ponto.getPressaoAlertaBar(),
                ponto.getPressaoCriticaBar(),
                inicio,
                fim,
                leituras.size(),
                leituras
        );
    }

    /**
     * Endpoint de descoberta para o serviço Python de IA listar todos os pontos ativos com hardware.
     */
    @Transactional(readOnly = true)
    public List<IaPontoResumoResponse> listarPontosAtivosParaIA() {
        return dispositivoRepository.findAllByAtivoTrueAndPontoMonitoramentoIsNotNull()
                .stream()
                .filter(d -> d.getEmpresa().isAtivo() && d.getPontoMonitoramento().isAtivo())
                .map(d -> {
                    PontoMonitoramento p = d.getPontoMonitoramento();
                    return new IaPontoResumoResponse(
                            d.getEmpresa().getId(),
                            p.getId(),
                            p.getNomeIdentificacao(),
                            p.getSetor().getNome(),
                            d.getId(),
                            d.getMacAddress(),
                            d.getStatusConexao(),
                            p.getTipoGas(),
                            p.getCapacidadeNominalLitros(),
                            p.getPressaoTrabalhoNormalBar(),
                            p.getPressaoAlertaBar(),
                            p.getPressaoCriticaBar()
                    );
                })
                .toList();
    }

    /**
     * Dataset enriquecido (ponto + cilindro ativo + série temporal) para inferência do modelo de IA.
     */
    @Transactional(readOnly = true)
    public IaDatasetResponse buscarDatasetParaIA(UUID pontoMonitoramentoId, int horas) {
        if (horas < 1 || horas > MAX_HORAS_DATASET_IA) {
            throw new BusinessRuleException("O parâmetro 'horas' deve estar entre 1 e " + MAX_HORAS_DATASET_IA + ".");
        }

        PontoMonitoramento ponto = pontoRepository.findById(pontoMonitoramentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Ponto de monitoramento não encontrado."));

        Dispositivo dispositivo = dispositivoRepository.findByPontoMonitoramentoId(ponto.getId())
                .orElseThrow(() -> new BusinessRuleException("Este ponto não possui dispositivo IoT vinculado."));

        TrocaCilindro cilindroAtual = trocaCilindroRepository
                .findFirstByEmpresaIdAndPontoMonitoramentoIdAndDataRetiradaIsNullOrderByDataInstalacaoDesc(
                        ponto.getEmpresa().getId(),
                        ponto.getId()
                )
                .orElse(null);

        OffsetDateTime fim = OffsetDateTime.now();
        OffsetDateTime inicio = fim.minusHours(horas);

        List<LeituraPontoResponse> leituras = leituraRepository
                .findAllByDispositivoIdAndTimestampLeituraBetweenOrderByTimestampLeituraAsc(
                        dispositivo.getId(), inicio, fim)
                .stream()
                .map(LeituraPontoResponse::from)
                .toList();

        return new IaDatasetResponse(
                ponto.getEmpresa().getId(),
                ponto.getId(),
                ponto.getNomeIdentificacao(),
                ponto.getTipoGas(),
                ponto.getCapacidadeNominalLitros(),
                ponto.getPressaoTrabalhoNormalBar(),
                ponto.getPressaoAlertaBar(),
                ponto.getPressaoCriticaBar(),
                cilindroAtual != null ? cilindroAtual.getNumeroSerieCilindro() : null,
                cilindroAtual != null ? cilindroAtual.getPressaoInicialMedidaBar() : null,
                cilindroAtual != null ? cilindroAtual.getDataInstalacao() : null,
                inicio,
                fim,
                leituras.size(),
                leituras
        );
    }

    private BigDecimal calcularNivelPercentual(BigDecimal pressaoAtual, BigDecimal pressaoNormal) {
        if (pressaoNormal == null || pressaoNormal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal pct = pressaoAtual
                .multiply(CEM)
                .divide(pressaoNormal, 2, RoundingMode.HALF_UP);

        if (pct.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (pct.compareTo(CEM) > 0) {
            return CEM;
        }
        return pct;
    }

    private String calcularStatusOperacional(PontoMonitoramento ponto, LeituraTelemetria ultima) {
        if (ultima == null) {
            return "SEM_DADOS";
        }
        if (ultima.getPressaoAtualBar().compareTo(ponto.getPressaoCriticaBar()) <= 0) {
            return "CRITICO";
        }
        if (ultima.getPressaoAtualBar().compareTo(ponto.getPressaoAlertaBar()) <= 0) {
            return "ALERTA";
        }
        return "NORMAL";
    }

    private PontoMonitoramento buscarPontoComEscopo(UUID pontoId) {
        if (TenantContext.isSuperAdmin()) {
            return pontoRepository.findById(pontoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ponto de monitoramento não encontrado."));
        }

        PontoMonitoramento ponto = pontoRepository.findByIdAndEmpresaId(pontoId, TenantContext.requireEmpresaId())
                .orElseThrow(() -> new ResourceNotFoundException("Ponto de monitoramento não encontrado."));

        UUID setorUsuario = TenantContext.getSetorId();
        if (setorUsuario != null && !ponto.getSetor().getId().equals(setorUsuario)) {
            throw new AccessDeniedException("Você não tem permissão para consultar telemetria de outro setor.");
        }

        return ponto;
    }

    private String normalizarMacAddress(String rawMac) {
        if (rawMac == null) {
            throw new BusinessRuleException("MAC Address inválido (esperados 12 dígitos hexadecimais): null");
        }
        String candidate = rawMac.trim().toUpperCase().replace("-", ":");
        if (MAC_HEX_12_PATTERN.matcher(candidate).matches()) {
            return String.format("%s:%s:%s:%s:%s:%s",
                    candidate.substring(0, 2), candidate.substring(2, 4), candidate.substring(4, 6),
                    candidate.substring(6, 8), candidate.substring(8, 10), candidate.substring(10, 12));
        }
        if (MAC_COLON_PATTERN.matcher(candidate).matches()) {
            return candidate;
        }
        throw new BusinessRuleException(
                "MAC Address inválido (esperados 12 dígitos hexadecimais): " + rawMac);
    }

    private UUID resolverEmpresaId(UUID empresaIdInformado) {
        if (TenantContext.isSuperAdmin()) {
            if (empresaIdInformado == null) {
                throw new BusinessRuleException("SUPER_ADMIN deve informar o empresaId para esta consulta.");
            }
            return empresaIdInformado;
        }
        return TenantContext.requireEmpresaId();
    }
}
