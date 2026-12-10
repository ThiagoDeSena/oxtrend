package br.com.oxtrend.api.modules.ativos.service;

import br.com.oxtrend.api.modules.ativos.dto.RegistrarTrocaCilindroRequest;
import br.com.oxtrend.api.modules.ativos.dto.TrocaCilindroResponse;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.entity.TrocaCilindro;
import br.com.oxtrend.api.modules.ativos.event.CilindroTrocadoEvent;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.ativos.repository.TrocaCilindroRepository;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TrocaCilindroService {

    private final TrocaCilindroRepository trocaRepository;
    private final PontoMonitoramentoRepository pontoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TrocaCilindroResponse registrarTroca(RegistrarTrocaCilindroRequest request) {
        PontoMonitoramento ponto = buscarPontoComEscopo(request.pontoMonitoramentoId());

        if (!ponto.isAtivo()) {
            throw new BusinessRuleException("Não é possível registrar troca de cilindro em ponto inativo.");
        }

        UUID empresaId = ponto.getEmpresa().getId();
        OffsetDateTime instanteTroca = request.dataInstalacao() != null
                ? request.dataInstalacao()
                : OffsetDateTime.now();

        // 1. Fecha o botijão físico anterior (se houver algum ativo conectado ao ponto)
        trocaRepository
                .findFirstByEmpresaIdAndPontoMonitoramentoIdAndDataRetiradaIsNullOrderByDataInstalacaoDesc(
                        empresaId,
                        ponto.getId()
                )
                .ifPresent(cilindroAnterior -> {
                    cilindroAnterior.setDataRetirada(instanteTroca);
                    cilindroAnterior.setPressaoFinalRetiradaBar(request.pressaoFinalRetiradaBar());
                    trocaRepository.save(cilindroAnterior);
                });

        Usuario operador = usuarioRepository.findById(TenantContext.getUsuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));

        // 2. Abre o histórico do novo cilindro instalado
        TrocaCilindro novaTroca = TrocaCilindro.builder()
                .empresa(ponto.getEmpresa())
                .pontoMonitoramento(ponto)
                .trocadoPorUsuario(operador)
                .numeroSerieCilindro(request.numeroSerieCilindro().trim().toUpperCase())
                .fornecedorGas(request.fornecedorGas() != null ? request.fornecedorGas().trim() : null)
                .dataValidadeTesteHidrostatico(request.dataValidadeTesteHidrostatico())
                .pressaoInicialMedidaBar(request.pressaoInicialMedidaBar())
                .dataInstalacao(instanteTroca)
                .observacoes(request.observacoes() != null ? request.observacoes().trim() : null)
                .build();

        TrocaCilindro salva = trocaRepository.save(novaTroca);

        // 3. Publica evento de domínio para o módulo de alertas auto-resolver incidentes abertos
        eventPublisher.publishEvent(new CilindroTrocadoEvent(
                empresaId,
                ponto.getId(),
                operador.getId(),
                salva.getPressaoInicialMedidaBar(),
                ponto.getPressaoAlertaBar(),
                salva.getDataInstalacao()
        ));

        return TrocaCilindroResponse.from(salva);
    }

    @Transactional(readOnly = true)
    public TrocaCilindroResponse buscarCilindroAtual(UUID pontoMonitoramentoId) {
        PontoMonitoramento ponto = buscarPontoComEscopo(pontoMonitoramentoId);

        TrocaCilindro atual = trocaRepository
                .findFirstByEmpresaIdAndPontoMonitoramentoIdAndDataRetiradaIsNullOrderByDataInstalacaoDesc(
                        ponto.getEmpresa().getId(),
                        ponto.getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("Nenhum cilindro ativo registrado para este ponto."));

        return TrocaCilindroResponse.from(atual);
    }

    @Transactional(readOnly = true)
    public List<TrocaCilindroResponse> listarHistoricoPorPonto(UUID pontoMonitoramentoId) {
        PontoMonitoramento ponto = buscarPontoComEscopo(pontoMonitoramentoId);

        return trocaRepository
                .findAllByEmpresaIdAndPontoMonitoramentoIdOrderByDataInstalacaoDesc(
                        ponto.getEmpresa().getId(),
                        ponto.getId()
                )
                .stream()
                .map(TrocaCilindroResponse::from)
                .toList();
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
            throw new AccessDeniedException("Você não tem permissão para operar cilindros de outro setor.");
        }

        return ponto;
    }
}
