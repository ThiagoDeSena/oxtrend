package br.com.oxtrend.api.modules.alertas.service;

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
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.SecurityTestUtils;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceTest {

    @Mock
    private NotificacaoRepository notificacaoRepository;

    @Mock
    private NotificacaoDestinatarioRepository destinatarioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private NotificacaoService notificacaoService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void reconhecerDeveMudarStatusParaReconhecidoERegistrarAuditoria() {
        UUID userId = UUID.randomUUID();
        UUID empresaId = UUID.randomUUID();
        UUID setorId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();

        SecurityTestUtils.mockOperador(userId, empresaId, setorId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor setor = Setor.builder().id(setorId).empresa(empresa).nome("UTI").ativo(true).build();
        PontoMonitoramento ponto = PontoMonitoramento.builder().id(UUID.randomUUID()).empresa(empresa).setor(setor).nomeIdentificacao("O2 UTI").build();
        Notificacao notif = Notificacao.builder()
                .id(notifId)
                .empresa(empresa)
                .pontoMonitoramento(ponto)
                .titulo("Alerta O2")
                .mensagem("Pressão baixa")
                .nivelSeveridade(NivelSeveridade.ALERTA)
                .statusIncidente(StatusIncidente.ABERTO)
                .build();
        Usuario operador = Usuario.builder().id(userId).nome("Operador UTI").build();

        when(notificacaoRepository.findByIdAndEmpresaId(notifId, empresaId)).thenReturn(Optional.of(notif));
        when(usuarioRepository.findById(userId)).thenReturn(Optional.of(operador));

        NotificacaoResponse resp = notificacaoService.reconhecer(notifId);

        assertThat(resp.statusIncidente()).isEqualTo(StatusIncidente.RECONHECIDO);
        assertThat(resp.reconhecidoPorNome()).isEqualTo("Operador UTI");
        assertThat(resp.reconhecidoEm()).isNotNull();
        verify(notificacaoRepository).save(notif);
    }

    @Test
    void reconhecerIncidenteJaResolvidoDeveLancarBusinessRuleException() {
        UUID userId = UUID.randomUUID();
        UUID empresaId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();

        SecurityTestUtils.mockAdminEmpresa(userId, empresaId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor setor = Setor.builder().id(UUID.randomUUID()).empresa(empresa).nome("UTI").build();
        PontoMonitoramento ponto = PontoMonitoramento.builder().id(UUID.randomUUID()).empresa(empresa).setor(setor).build();
        Notificacao notif = Notificacao.builder()
                .id(notifId)
                .empresa(empresa)
                .pontoMonitoramento(ponto)
                .statusIncidente(StatusIncidente.RESOLVIDO)
                .build();

        when(notificacaoRepository.findByIdAndEmpresaId(notifId, empresaId)).thenReturn(Optional.of(notif));

        assertThatThrownBy(() -> notificacaoService.reconhecer(notifId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("já foi resolvido");
    }

    @Test
    void operadorRestritoNaoPodeResolverIncidenteDeOutroSetor() {
        UUID empresaId = UUID.randomUUID();
        UUID setorOperador = UUID.randomUUID();
        UUID outroSetorId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();

        SecurityTestUtils.mockOperador(UUID.randomUUID(), empresaId, setorOperador);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor outroSetor = Setor.builder().id(outroSetorId).empresa(empresa).nome("Centro Cirúrgico").build();
        PontoMonitoramento ponto = PontoMonitoramento.builder().id(UUID.randomUUID()).empresa(empresa).setor(outroSetor).build();
        Notificacao notif = Notificacao.builder().id(notifId).empresa(empresa).pontoMonitoramento(ponto).statusIncidente(StatusIncidente.ABERTO).build();

        when(notificacaoRepository.findByIdAndEmpresaId(notifId, empresaId)).thenReturn(Optional.of(notif));

        assertThatThrownBy(() -> notificacaoService.resolver(notifId))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void marcarComoLidaDeveAtualizarLidoEmEStatusLido() {
        UUID userId = UUID.randomUUID();
        UUID destId = UUID.randomUUID();
        SecurityTestUtils.mockOperador(userId, UUID.randomUUID(), null);

        NotificacaoDestinatario dest = NotificacaoDestinatario.builder()
                .id(destId)
                .canal(CanalNotificacao.SISTEMA)
                .statusEntrega(StatusEntregaNotificacao.ENVIADO)
                .build();

        when(destinatarioRepository.findByIdAndUsuarioId(destId, userId)).thenReturn(Optional.of(dest));

        notificacaoService.marcarComoLida(destId);

        assertThat(dest.getStatusEntrega()).isEqualTo(StatusEntregaNotificacao.LIDO);
        assertThat(dest.getLidoEm()).isNotNull();
        verify(destinatarioRepository).save(dest);
    }
}
