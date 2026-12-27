package br.com.oxtrend.api.modules.telemetria.service;

import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.service.AlertaMotorService;
import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.entity.TrocaCilindro;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.enums.TipoGas;
import br.com.oxtrend.api.modules.ativos.repository.DispositivoRepository;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.ativos.repository.TrocaCilindroRepository;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.telemetria.dto.DashboardPontoCardResponse;
import br.com.oxtrend.api.modules.telemetria.dto.IaDatasetResponse;
import br.com.oxtrend.api.modules.telemetria.dto.IngestaoTelemetriaRequest;
import br.com.oxtrend.api.modules.telemetria.dto.IngestaoTelemetriaResponse;
import br.com.oxtrend.api.modules.telemetria.entity.LeituraTelemetria;
import br.com.oxtrend.api.modules.telemetria.repository.LeituraTelemetriaRepository;
import br.com.oxtrend.api.security.SecurityTestUtils;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelemetriaServiceTest {

    @Mock
    private DispositivoRepository dispositivoRepository;

    @Mock
    private PontoMonitoramentoRepository pontoRepository;

    @Mock
    private TrocaCilindroRepository trocaCilindroRepository;

    @Mock
    private LeituraTelemetriaRepository leituraRepository;

    @Mock
    private AlertaMotorService alertaMotorService;

    @InjectMocks
    private TelemetriaService telemetriaService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private Dispositivo criarDispositivoVinculado() {
        Empresa empresa = Empresa.builder().id(UUID.randomUUID()).ativo(true).build();
        Setor setor = Setor.builder().id(UUID.randomUUID()).empresa(empresa).nome("UTI").ativo(true).build();
        PontoMonitoramento ponto = PontoMonitoramento.builder()
                .id(UUID.randomUUID())
                .empresa(empresa)
                .setor(setor)
                .nomeIdentificacao("O2 UTI")
                .tipoGas(TipoGas.OXIGENIO_MEDICINAL)
                .capacidadeNominalLitros(new BigDecimal("50.00"))
                .pressaoTrabalhoNormalBar(new BigDecimal("200.00"))
                .pressaoAlertaBar(new BigDecimal("50.00"))
                .pressaoCriticaBar(new BigDecimal("20.00"))
                .ativo(true)
                .build();

        return Dispositivo.builder()
                .id(UUID.randomUUID())
                .empresa(empresa)
                .pontoMonitoramento(ponto)
                .macAddress("AA:BB:CC:DD:EE:FF")
                .statusConexao(StatusConexao.OFFLINE)
                .ativo(true)
                .build();
    }

    @Test
    void ingerirDeveCalcularNivelAtualizarStatusOnlineEDispararAvaliacaoDeAlerta() {
        Dispositivo disp = criarDispositivoVinculado();
        OffsetDateTime ts = OffsetDateTime.now();

        when(dispositivoRepository.findByMacAddress("AA:BB:CC:DD:EE:FF")).thenReturn(Optional.of(disp));
        when(leituraRepository.existsByDispositivoIdAndTimestampLeitura(disp.getId(), ts)).thenReturn(false);
        when(leituraRepository.saveAndFlush(any(LeituraTelemetria.class))).thenAnswer(inv -> {
            LeituraTelemetria l = inv.getArgument(0);
            l.setId(101L);
            return l;
        });
        when(alertaMotorService.avaliarLeitura(eq(disp.getPontoMonitoramento()), any(), eq(ts)))
                .thenReturn(Optional.of(Notificacao.builder().id(UUID.randomUUID()).build()));

        IngestaoTelemetriaResponse resp = telemetriaService.ingerir(new IngestaoTelemetriaRequest(
                " aa:bb:cc:dd:ee:ff ",
                new BigDecimal("40.00"), // 40 / 200 = 20.00%
                new BigDecimal("24.50"),
                new BigDecimal("3.30"),
                (short) -62,
                ts,
                "v2.0.1"
        ));

        assertThat(resp.leituraId()).isEqualTo(101L);
        assertThat(resp.duplicada()).isFalse();
        assertThat(resp.alertaGerado()).isTrue();
        assertThat(resp.nivelCalculadoPct()).isEqualByComparingTo("20.00");
        assertThat(disp.getStatusConexao()).isEqualTo(StatusConexao.ONLINE);
        assertThat(disp.getVersaoFirmware()).isEqualTo("v2.0.1");
        verify(dispositivoRepository).save(disp);
    }

    @Test
    void ingerirPacoteDuplicadoDeveSerIdempotenteSemSalvarNovamente() {
        Dispositivo disp = criarDispositivoVinculado();
        OffsetDateTime ts = OffsetDateTime.now();

        when(dispositivoRepository.findByMacAddress("AA:BB:CC:DD:EE:FF")).thenReturn(Optional.of(disp));
        when(leituraRepository.existsByDispositivoIdAndTimestampLeitura(disp.getId(), ts)).thenReturn(true);

        IngestaoTelemetriaResponse resp = telemetriaService.ingerir(new IngestaoTelemetriaRequest(
                "AA:BB:CC:DD:EE:FF",
                new BigDecimal("215.00"), // Acima de 200 bar -> clamp em 100.00%
                null,
                null,
                null,
                ts,
                null
        ));

        assertThat(resp.duplicada()).isTrue();
        assertThat(resp.alertaGerado()).isFalse();
        assertThat(resp.nivelCalculadoPct()).isEqualByComparingTo("100.00");
        verify(leituraRepository, never()).saveAndFlush(any());
        verifyNoInteractions(alertaMotorService);
    }

    @Test
    void buscarSerieTemporalDeveBloquearJanelaMaiorQue7Dias() {
        Dispositivo disp = criarDispositivoVinculado();
        PontoMonitoramento ponto = disp.getPontoMonitoramento();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), ponto.getEmpresa().getId());

        when(pontoRepository.findByIdAndEmpresaId(ponto.getId(), ponto.getEmpresa().getId()))
                .thenReturn(Optional.of(ponto));

        OffsetDateTime fim = OffsetDateTime.now();
        OffsetDateTime inicio = fim.minusDays(10);

        assertThatThrownBy(() -> telemetriaService.buscarSerieTemporal(ponto.getId(), inicio, fim))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("7 dias");
    }

    @Test
    void listarDashboardDeveClassificarStatusOperacionalCorretamente() {
        Dispositivo disp = criarDispositivoVinculado();
        PontoMonitoramento ponto = disp.getPontoMonitoramento();
        UUID empresaId = ponto.getEmpresa().getId();

        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        LeituraTelemetria leituraCritica = LeituraTelemetria.builder()
                .id(55L)
                .dispositivo(disp)
                .pressaoAtualBar(new BigDecimal("18.00"))
                .nivelCalculadoPct(new BigDecimal("9.00"))
                .timestampLeitura(OffsetDateTime.now())
                .build();

        when(pontoRepository.findAllByEmpresaIdAndAtivoTrue(empresaId)).thenReturn(List.of(ponto));
        when(dispositivoRepository.findAllByEmpresaIdAndAtivoTrue(empresaId)).thenReturn(List.of(disp));
        when(leituraRepository.findTopByDispositivoIdOrderByTimestampLeituraDesc(disp.getId()))
                .thenReturn(Optional.of(leituraCritica));

        List<DashboardPontoCardResponse> cards = telemetriaService.listarDashboard(null, null);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).statusOperacional()).isEqualTo("CRITICO");
        assertThat(cards.get(0).pressaoAtualBar()).isEqualByComparingTo("18.00");
    }

    @Test
    void buscarDatasetParaIADeveEnriquecerComCilindroAtivo() {
        Dispositivo disp = criarDispositivoVinculado();
        PontoMonitoramento ponto = disp.getPontoMonitoramento();

        TrocaCilindro cilindroAtivo = TrocaCilindro.builder()
                .id(UUID.randomUUID())
                .empresa(ponto.getEmpresa())
                .pontoMonitoramento(ponto)
                .numeroSerieCilindro("CIL-9988")
                .pressaoInicialMedidaBar(new BigDecimal("198.00"))
                .dataInstalacao(OffsetDateTime.now().minusHours(12))
                .build();

        when(pontoRepository.findById(ponto.getId())).thenReturn(Optional.of(ponto));
        when(dispositivoRepository.findByPontoMonitoramentoId(ponto.getId())).thenReturn(Optional.of(disp));
        when(trocaCilindroRepository.findFirstByEmpresaIdAndPontoMonitoramentoIdAndDataRetiradaIsNullOrderByDataInstalacaoDesc(
                ponto.getEmpresa().getId(), ponto.getId()
        )).thenReturn(Optional.of(cilindroAtivo));
        when(leituraRepository.findAllByDispositivoIdAndTimestampLeituraBetweenOrderByTimestampLeituraAsc(
                eq(disp.getId()), any(), any()
        )).thenReturn(List.of());

        IaDatasetResponse dataset = telemetriaService.buscarDatasetParaIA(ponto.getId(), 24);

        assertThat(dataset.cilindroAtualNumeroSerie()).isEqualTo("CIL-9988");
        assertThat(dataset.cilindroAtualPressaoInicialBar()).isEqualByComparingTo("198.00");
        assertThat(dataset.pontoMonitoramentoId()).isEqualTo(ponto.getId());
    }

    @Test
    void ingerirDeveNormalizarMacSemDoisPontosOuComHifens() {
        Dispositivo disp = criarDispositivoVinculado();
        disp.setMacAddress("60:8A:E9:18:15:AC");
        OffsetDateTime ts = OffsetDateTime.now();

        when(dispositivoRepository.findByMacAddress("60:8A:E9:18:15:AC")).thenReturn(Optional.of(disp));
        when(leituraRepository.existsByDispositivoIdAndTimestampLeitura(disp.getId(), ts)).thenReturn(true);

        IngestaoTelemetriaResponse respCompacto = telemetriaService.ingerir(new IngestaoTelemetriaRequest(
                " 608ae91815ac ",
                new BigDecimal("180.00"),
                null,
                null,
                null,
                ts,
                null
        ));

        IngestaoTelemetriaResponse respHifen = telemetriaService.ingerir(new IngestaoTelemetriaRequest(
                "60-8a-e9-18-15-ac",
                new BigDecimal("180.00"),
                null,
                null,
                null,
                ts,
                null
        ));

        assertThat(respCompacto.duplicada()).isTrue();
        assertThat(respHifen.duplicada()).isTrue();
        verify(dispositivoRepository, times(2)).findByMacAddress("60:8A:E9:18:15:AC");
    }

    @Test
    void ingerirDeveRejeitarMacAddressInvalidoComBusinessRuleException() {
        assertThatThrownBy(() -> telemetriaService.ingerir(new IngestaoTelemetriaRequest(
                "608AE91815",
                new BigDecimal("150.00"),
                null,
                null,
                null,
                OffsetDateTime.now(),
                null
        )))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("MAC Address inválido");

        verifyNoInteractions(dispositivoRepository);
    }
}
