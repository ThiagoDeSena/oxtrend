package br.com.oxtrend.api.modules.alertas.service;

import br.com.oxtrend.api.modules.alertas.dto.AlertaIaRequest;
import br.com.oxtrend.api.modules.alertas.dto.NotificacaoResponse;
import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.entity.NotificacaoDestinatario;
import br.com.oxtrend.api.modules.alertas.enums.NivelSeveridade;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;
import br.com.oxtrend.api.modules.alertas.repository.NotificacaoDestinatarioRepository;
import br.com.oxtrend.api.modules.alertas.repository.NotificacaoRepository;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.event.CilindroTrocadoEvent;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertaMotorServiceTest {

    @Mock
    private NotificacaoRepository notificacaoRepository;

    @Mock
    private NotificacaoDestinatarioRepository destinatarioRepository;

    @Mock
    private PontoMonitoramentoRepository pontoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private AlertaMotorService alertaMotorService;

    private PontoMonitoramento criarPontoPadrao() {
        Empresa empresa = Empresa.builder().id(UUID.randomUUID()).ativo(true).build();
        Setor setor = Setor.builder().id(UUID.randomUUID()).empresa(empresa).nome("UTI Adulto").ativo(true).build();
        return PontoMonitoramento.builder()
                .id(UUID.randomUUID())
                .empresa(empresa)
                .setor(setor)
                .nomeIdentificacao("Rede O2 UTI")
                .pressaoTrabalhoNormalBar(new BigDecimal("180.00"))
                .pressaoAlertaBar(new BigDecimal("50.00"))
                .pressaoCriticaBar(new BigDecimal("20.00"))
                .ativo(true)
                .build();
    }

    @Test
    void avaliarLeituraEmPressaoNormalNaoDeveAbrirIncidente() {
        PontoMonitoramento ponto = criarPontoPadrao();

        Optional<Notificacao> res = alertaMotorService.avaliarLeitura(
                ponto, new BigDecimal("120.00"), OffsetDateTime.now()
        );

        assertThat(res).isEmpty();
        verifyNoInteractions(notificacaoRepository, destinatarioRepository);
    }

    @Test
    void avaliarLeituraDevePermitirEscalonamentoDeAlertaParaCriticoEDistribuirInbox() {
        PontoMonitoramento ponto = criarPontoPadrao();
        Usuario assinante = Usuario.builder().id(UUID.randomUUID()).nome("Enfermeiro Chefe").ativo(true).recebeAlertas(true).build();

        // Mesmo que já exista ALERTA aberto, para CRITICO retorna false no anti-spam por severidade
        when(notificacaoRepository.existsByPontoMonitoramentoIdAndNivelSeveridadeAndStatusIncidenteIn(
                eq(ponto.getId()), eq(NivelSeveridade.CRITICO), any()
        )).thenReturn(false);

        when(notificacaoRepository.saveAndFlush(any(Notificacao.class))).thenAnswer(inv -> {
            Notificacao n = inv.getArgument(0);
            n.setId(UUID.randomUUID());
            return n;
        });

        when(usuarioRepository.findAssinantesElegiveisParaPonto(ponto.getEmpresa().getId(), ponto.getSetor().getId()))
                .thenReturn(List.of(assinante));

        Optional<Notificacao> gerada = alertaMotorService.avaliarLeitura(
                ponto, new BigDecimal("15.00"), OffsetDateTime.now()
        );

        assertThat(gerada).isPresent();
        assertThat(gerada.get().getNivelSeveridade()).isEqualTo(NivelSeveridade.CRITICO);
        assertThat(gerada.get().getStatusIncidente()).isEqualTo(StatusIncidente.ABERTO);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<NotificacaoDestinatario>> captor = ArgumentCaptor.forClass(List.class);
        verify(destinatarioRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().get(0).getUsuario().getId()).isEqualTo(assinante.getId());
    }

    @Test
    void aoTrocarCilindroCheioDeveAutoResolverIncidentesAbertos() {
        PontoMonitoramento ponto = criarPontoPadrao();
        UUID operadorId = UUID.randomUUID();
        Usuario operador = Usuario.builder().id(operadorId).nome("Operador Plantão").build();

        Notificacao aberta = Notificacao.builder()
                .id(UUID.randomUUID())
                .empresa(ponto.getEmpresa())
                .pontoMonitoramento(ponto)
                .nivelSeveridade(NivelSeveridade.CRITICO)
                .statusIncidente(StatusIncidente.ABERTO)
                .build();

        when(notificacaoRepository.findAllByPontoMonitoramentoIdAndStatusIncidenteIn(eq(ponto.getId()), any()))
                .thenReturn(List.of(aberta));
        when(usuarioRepository.findById(operadorId)).thenReturn(Optional.of(operador));

        alertaMotorService.aoTrocarCilindro(new CilindroTrocadoEvent(
                ponto.getEmpresa().getId(),
                ponto.getId(),
                operadorId,
                new BigDecimal("190.00"),
                new BigDecimal("50.00"),
                OffsetDateTime.now()
        ));

        assertThat(aberta.getStatusIncidente()).isEqualTo(StatusIncidente.RESOLVIDO);
        assertThat(aberta.getResolvidoPorUsuario()).isEqualTo(operador);
        assertThat(aberta.getResolvidoEm()).isNotNull();
        verify(notificacaoRepository).saveAll(List.of(aberta));
    }

    @Test
    void registrarAlertaIADeveBloquearPontoInativo() {
        PontoMonitoramento pontoInativo = criarPontoPadrao();
        pontoInativo.setAtivo(false);

        when(pontoRepository.findById(pontoInativo.getId())).thenReturn(Optional.of(pontoInativo));

        AlertaIaRequest req = new AlertaIaRequest(
                pontoInativo.getId(),
                "Microvazamento detectado",
                "Taxa de queda 3x acima da média histórica",
                NivelSeveridade.ALERTA,
                new BigDecimal("140.00"),
                null
        );

        assertThatThrownBy(() -> alertaMotorService.registrarAlertaIA(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inativa");
    }

    @Test
    void registrarAlertaIADeveCriarIncidentePreditivoValido() {
        PontoMonitoramento ponto = criarPontoPadrao();

        when(pontoRepository.findById(ponto.getId())).thenReturn(Optional.of(ponto));
        when(notificacaoRepository.existsByPontoMonitoramentoIdAndNivelSeveridadeAndStatusIncidenteIn(
                eq(ponto.getId()), eq(NivelSeveridade.ALERTA), any()
        )).thenReturn(false);
        when(notificacaoRepository.saveAndFlush(any(Notificacao.class))).thenAnswer(inv -> {
            Notificacao n = inv.getArgument(0);
            n.setId(UUID.randomUUID());
            return n;
        });
        when(usuarioRepository.findAssinantesElegiveisParaPonto(any(), any())).thenReturn(List.of());

        NotificacaoResponse resp = alertaMotorService.registrarAlertaIA(new AlertaIaRequest(
                ponto.getId(),
                "Autonomia estimada < 3h",
                "Previsão IA indica esgotamento às 14:30.",
                NivelSeveridade.ALERTA,
                new BigDecimal("62.00"),
                null
        ));

        assertThat(resp.id()).isNotNull();
        assertThat(resp.titulo()).isEqualTo("Autonomia estimada < 3h");
        assertThat(resp.setorNome()).isEqualTo("UTI Adulto");
    }
}
