package br.com.oxtrend.api.modules.ativos.service;

import br.com.oxtrend.api.modules.ativos.dto.RegistrarTrocaCilindroRequest;
import br.com.oxtrend.api.modules.ativos.dto.TrocaCilindroResponse;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.entity.TrocaCilindro;
import br.com.oxtrend.api.modules.ativos.event.CilindroTrocadoEvent;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.ativos.repository.TrocaCilindroRepository;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrocaCilindroServiceTest {

    @Mock
    private TrocaCilindroRepository trocaRepository;

    @Mock
    private PontoMonitoramentoRepository pontoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TrocaCilindroService trocaService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registrarTrocaDeveFecharCilindroAnteriorAbrirNovoEPublicarEvento() {
        UUID userId = UUID.randomUUID();
        UUID empresaId = UUID.randomUUID();
        UUID setorId = UUID.randomUUID();
        UUID pontoId = UUID.randomUUID();

        SecurityTestUtils.mockOperador(userId, empresaId, setorId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor setor = Setor.builder().id(setorId).empresa(empresa).nome("UTI").ativo(true).build();
        PontoMonitoramento ponto = PontoMonitoramento.builder()
                .id(pontoId)
                .empresa(empresa)
                .setor(setor)
                .nomeIdentificacao("Manifold UTI")
                .pressaoAlertaBar(new BigDecimal("45.00"))
                .ativo(true)
                .build();

        TrocaCilindro cilindroAntigo = TrocaCilindro.builder()
                .id(UUID.randomUUID())
                .empresa(empresa)
                .pontoMonitoramento(ponto)
                .numeroSerieCilindro("CIL-ANTIGO")
                .pressaoInicialMedidaBar(new BigDecimal("190.00"))
                .dataInstalacao(OffsetDateTime.now().minusDays(3))
                .build();

        Usuario operador = Usuario.builder().id(userId).nome("Operador UTI").ativo(true).build();

        when(pontoRepository.findByIdAndEmpresaId(pontoId, empresaId)).thenReturn(Optional.of(ponto));
        when(trocaRepository.findFirstByEmpresaIdAndPontoMonitoramentoIdAndDataRetiradaIsNullOrderByDataInstalacaoDesc(
                empresaId, pontoId
        )).thenReturn(Optional.of(cilindroAntigo));
        when(usuarioRepository.findById(userId)).thenReturn(Optional.of(operador));
        when(trocaRepository.save(any(TrocaCilindro.class))).thenAnswer(inv -> {
            TrocaCilindro t = inv.getArgument(0);
            if (t.getId() == null) {
                t.setId(UUID.randomUUID());
            }
            return t;
        });

        RegistrarTrocaCilindroRequest request = new RegistrarTrocaCilindroRequest(
                pontoId,
                " cil-novo-2026 ",
                "White Martins",
                LocalDate.of(2029, 6, 1),
                new BigDecimal("195.00"),
                new BigDecimal("18.50"),
                null,
                "Troca preventiva"
        );

        TrocaCilindroResponse response = trocaService.registrarTroca(request);

        // 1. Cilindro anterior encerrado com pressão residual
        assertThat(cilindroAntigo.getDataRetirada()).isNotNull();
        assertThat(cilindroAntigo.getPressaoFinalRetiradaBar()).isEqualByComparingTo("18.50");

        // 2. Novo cilindro registrado
        assertThat(response.numeroSerieCilindro()).isEqualTo("CIL-NOVO-2026");
        assertThat(response.pressaoInicialMedidaBar()).isEqualByComparingTo("195.00");
        assertThat(response.trocadoPorUsuarioNome()).isEqualTo("Operador UTI");

        // 3. Evento publicado para desacoplar módulo alertas
        ArgumentCaptor<CilindroTrocadoEvent> eventCaptor = ArgumentCaptor.forClass(CilindroTrocadoEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        CilindroTrocadoEvent published = eventCaptor.getValue();
        assertThat(published.empresaId()).isEqualTo(empresaId);
        assertThat(published.pontoMonitoramentoId()).isEqualTo(pontoId);
        assertThat(published.trocadoPorUsuarioId()).isEqualTo(userId);
        assertThat(published.pressaoInicialMedidaBar()).isEqualByComparingTo("195.00");
        assertThat(published.pressaoAlertaBar()).isEqualByComparingTo("45.00");
    }

    @Test
    void operadorRestritoNaoPodeRegistrarTrocaEmPontoDeOutroSetor() {
        UUID empresaId = UUID.randomUUID();
        UUID setorOperador = UUID.randomUUID();
        UUID outroSetorId = UUID.randomUUID();
        UUID pontoId = UUID.randomUUID();

        SecurityTestUtils.mockOperador(UUID.randomUUID(), empresaId, setorOperador);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor outroSetor = Setor.builder().id(outroSetorId).empresa(empresa).ativo(true).build();
        PontoMonitoramento ponto = PontoMonitoramento.builder()
                .id(pontoId)
                .empresa(empresa)
                .setor(outroSetor)
                .ativo(true)
                .build();

        when(pontoRepository.findByIdAndEmpresaId(pontoId, empresaId)).thenReturn(Optional.of(ponto));

        RegistrarTrocaCilindroRequest request = new RegistrarTrocaCilindroRequest(
                pontoId,
                "CIL-01",
                null,
                null,
                new BigDecimal("180.00"),
                null,
                null,
                null
        );

        assertThatThrownBy(() -> trocaService.registrarTroca(request))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(trocaRepository, eventPublisher);
    }
}
