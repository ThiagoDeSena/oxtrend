package br.com.oxtrend.api.modules.alertas.service;

import br.com.oxtrend.api.modules.alertas.dto.ContagemNaoLidasResponse;
import br.com.oxtrend.api.modules.alertas.dto.InboxNotificacaoResponse;
import br.com.oxtrend.api.modules.alertas.dto.NotificacaoResponse;
import br.com.oxtrend.api.modules.alertas.entity.Notificacao;
import br.com.oxtrend.api.modules.alertas.entity.NotificacaoDestinatario;
import br.com.oxtrend.api.modules.alertas.enums.CanalNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.StatusEntregaNotificacao;
import br.com.oxtrend.api.modules.alertas.enums.StatusIncidente;
import br.com.oxtrend.api.modules.alertas.repository.NotificacaoDestinatarioRepository;
import br.com.oxtrend.api.modules.alertas.repository.NotificacaoRepository;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final NotificacaoDestinatarioRepository destinatarioRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> listarIncidentes(UUID empresaIdParam, StatusIncidente status) {
        UUID empresaId = resolverEmpresaId(empresaIdParam);
        UUID setorUsuario = TenantContext.getSetorId();

        List<Notificacao> lista;
        if (setorUsuario != null) {
            lista = status != null
                    ? notificacaoRepository.findAllByEmpresaIdAndPontoMonitoramentoSetorIdAndStatusIncidenteOrderByCreatedAtDesc(
                            empresaId, setorUsuario, status)
                    : notificacaoRepository.findAllByEmpresaIdAndPontoMonitoramentoSetorIdOrderByCreatedAtDesc(
                            empresaId, setorUsuario);
        } else {
            lista = status != null
                    ? notificacaoRepository.findAllByEmpresaIdAndStatusIncidenteOrderByCreatedAtDesc(empresaId, status)
                    : notificacaoRepository.findAllByEmpresaIdOrderByCreatedAtDesc(empresaId);
        }

        return lista.stream().map(NotificacaoResponse::from).toList();
    }

    @Transactional
    public NotificacaoResponse reconhecer(UUID notificacaoId) {
        Notificacao notificacao = buscarComEscopo(notificacaoId);

        if (notificacao.getStatusIncidente() == StatusIncidente.RESOLVIDO) {
            throw new BusinessRuleException("Este incidente já foi resolvido e não pode ser reconhecido.");
        }

        if (notificacao.getStatusIncidente() == StatusIncidente.ABERTO) {
            Usuario operador = usuarioRepository.findById(TenantContext.getUsuarioId())
                    .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
            notificacao.setStatusIncidente(StatusIncidente.RECONHECIDO);
            notificacao.setReconhecidoPorUsuario(operador);
            notificacao.setReconhecidoEm(OffsetDateTime.now());
            notificacaoRepository.save(notificacao);
        }

        return NotificacaoResponse.from(notificacao);
    }

    @Transactional
    public NotificacaoResponse resolver(UUID notificacaoId) {
        Notificacao notificacao = buscarComEscopo(notificacaoId);

        if (notificacao.getStatusIncidente() != StatusIncidente.RESOLVIDO) {
            Usuario operador = usuarioRepository.findById(TenantContext.getUsuarioId())
                    .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
            OffsetDateTime agora = OffsetDateTime.now();

            if (notificacao.getReconhecidoPorUsuario() == null) {
                notificacao.setReconhecidoPorUsuario(operador);
                notificacao.setReconhecidoEm(agora);
            }
            notificacao.setStatusIncidente(StatusIncidente.RESOLVIDO);
            notificacao.setResolvidoPorUsuario(operador);
            notificacao.setResolvidoEm(agora);
            notificacaoRepository.save(notificacao);
        }

        return NotificacaoResponse.from(notificacao);
    }

    @Transactional(readOnly = true)
    public List<InboxNotificacaoResponse> listarMinhaInbox() {
        UUID usuarioId = TenantContext.getUsuarioId();
        return destinatarioRepository
                .findTop50ByUsuarioIdAndCanalOrderByCreatedAtDesc(usuarioId, CanalNotificacao.SISTEMA)
                .stream()
                .map(InboxNotificacaoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContagemNaoLidasResponse contarNaoLidas() {
        long total = destinatarioRepository.countByUsuarioIdAndCanalAndLidoEmIsNull(
                TenantContext.getUsuarioId(),
                CanalNotificacao.SISTEMA
        );
        return new ContagemNaoLidasResponse(total);
    }

    @Transactional
    public void marcarComoLida(UUID destinatarioId) {
        NotificacaoDestinatario dest = destinatarioRepository
                .findByIdAndUsuarioId(destinatarioId, TenantContext.getUsuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada na sua caixa de entrada."));

        if (dest.getLidoEm() == null) {
            dest.setLidoEm(OffsetDateTime.now());
            dest.setStatusEntrega(StatusEntregaNotificacao.LIDO);
            destinatarioRepository.save(dest);
        }
    }

    private Notificacao buscarComEscopo(UUID id) {
        if (TenantContext.isSuperAdmin()) {
            return notificacaoRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Incidente não encontrado."));
        }

        Notificacao notificacao = notificacaoRepository.findByIdAndEmpresaId(id, TenantContext.requireEmpresaId())
                .orElseThrow(() -> new ResourceNotFoundException("Incidente não encontrado."));

        UUID setorUsuario = TenantContext.getSetorId();
        if (setorUsuario != null && !notificacao.getPontoMonitoramento().getSetor().getId().equals(setorUsuario)) {
            throw new AccessDeniedException("Você não tem permissão para atuar em incidentes de outro setor.");
        }

        return notificacao;
    }

    private UUID resolverEmpresaId(UUID empresaIdInformado) {
        if (TenantContext.isSuperAdmin()) {
            if (empresaIdInformado == null) {
                throw new BusinessRuleException("SUPER_ADMIN deve informar o empresaId para consultar incidentes.");
            }
            return empresaIdInformado;
        }
        return TenantContext.requireEmpresaId();
    }
}
