package br.com.oxtrend.api.modules.ativos.service;

import br.com.oxtrend.api.modules.ativos.dto.PontoMonitoramentoRequest;
import br.com.oxtrend.api.modules.ativos.dto.PontoMonitoramentoResponse;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.modules.identidade.repository.SetorRepository;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PontoMonitoramentoService {

    private final PontoMonitoramentoRepository pontoRepository;
    private final EmpresaRepository empresaRepository;
    private final SetorRepository setorRepository;

    @Transactional
    public PontoMonitoramentoResponse criar(PontoMonitoramentoRequest request) {
        validarLimiaresPressao(
                request.pressaoTrabalhoNormalBar(),
                request.pressaoAlertaBar(),
                request.pressaoCriticaBar()
        );

        UUID empresaId = resolverEmpresaId(request.empresaId());
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));

        if (!empresa.isAtivo()) {
            throw new BusinessRuleException("Não é possível criar ponto de monitoramento em empresa inativa.");
        }

        Setor setor = setorRepository.findByIdAndEmpresaId(request.setorId(), empresaId)
                .orElseThrow(() -> new BusinessRuleException("Setor não encontrado para a empresa informada."));

        if (!setor.isAtivo()) {
            throw new BusinessRuleException("Não é possível vincular ponto de monitoramento a um setor inativo.");
        }

        PontoMonitoramento ponto = PontoMonitoramento.builder()
                .empresa(empresa)
                .setor(setor)
                .nomeIdentificacao(request.nomeIdentificacao().trim())
                .localizacaoEspecifica(request.localizacaoEspecifica() != null ? request.localizacaoEspecifica().trim() : null)
                .tipoGas(request.tipoGas())
                .capacidadeNominalLitros(request.capacidadeNominalLitros())
                .pressaoTrabalhoNormalBar(request.pressaoTrabalhoNormalBar())
                .pressaoAlertaBar(request.pressaoAlertaBar())
                .pressaoCriticaBar(request.pressaoCriticaBar())
                .ativo(true)
                .build();

        return PontoMonitoramentoResponse.from(pontoRepository.save(ponto));
    }

    @Transactional(readOnly = true)
    public List<PontoMonitoramentoResponse> listarAtivos(UUID empresaIdParam, UUID setorIdParam) {
        UUID empresaId = resolverEmpresaId(empresaIdParam);
        UUID setorUsuario = TenantContext.getSetorId();

        // Operador vinculado a um setor enxerga exclusivamente o seu próprio setor
        UUID setorEfetivo = setorUsuario != null ? setorUsuario : setorIdParam;

        List<PontoMonitoramento> pontos = setorEfetivo != null
                ? pontoRepository.findAllByEmpresaIdAndSetorIdAndAtivoTrue(empresaId, setorEfetivo)
                : pontoRepository.findAllByEmpresaIdAndAtivoTrue(empresaId);

        return pontos.stream()
                .map(PontoMonitoramentoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PontoMonitoramentoResponse buscarPorId(UUID id) {
        PontoMonitoramento ponto = buscarComEscopo(id);
        return PontoMonitoramentoResponse.from(ponto);
    }

    @Transactional
    public PontoMonitoramentoResponse atualizar(UUID id, PontoMonitoramentoRequest request) {
        validarLimiaresPressao(
                request.pressaoTrabalhoNormalBar(),
                request.pressaoAlertaBar(),
                request.pressaoCriticaBar()
        );

        PontoMonitoramento ponto = buscarComEscopo(id);
        UUID empresaId = ponto.getEmpresa().getId();

        Setor setor = setorRepository.findByIdAndEmpresaId(request.setorId(), empresaId)
                .orElseThrow(() -> new BusinessRuleException("Setor não encontrado para a empresa do ponto."));

        if (!setor.isAtivo()) {
            throw new BusinessRuleException("Não é possível mover o ponto para um setor inativo.");
        }

        ponto.setSetor(setor);
        ponto.setNomeIdentificacao(request.nomeIdentificacao().trim());
        ponto.setLocalizacaoEspecifica(request.localizacaoEspecifica() != null ? request.localizacaoEspecifica().trim() : null);
        ponto.setTipoGas(request.tipoGas());
        ponto.setCapacidadeNominalLitros(request.capacidadeNominalLitros());
        ponto.setPressaoTrabalhoNormalBar(request.pressaoTrabalhoNormalBar());
        ponto.setPressaoAlertaBar(request.pressaoAlertaBar());
        ponto.setPressaoCriticaBar(request.pressaoCriticaBar());

        return PontoMonitoramentoResponse.from(pontoRepository.save(ponto));
    }

    @Transactional
    public void desativar(UUID id) {
        PontoMonitoramento ponto = buscarComEscopo(id);
        ponto.setAtivo(false);
        pontoRepository.save(ponto);
    }

    private PontoMonitoramento buscarComEscopo(UUID id) {
        if (TenantContext.isSuperAdmin()) {
            return pontoRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Ponto de monitoramento não encontrado."));
        }

        PontoMonitoramento ponto = pontoRepository.findByIdAndEmpresaId(id, TenantContext.requireEmpresaId())
                .orElseThrow(() -> new ResourceNotFoundException("Ponto de monitoramento não encontrado."));

        UUID setorUsuario = TenantContext.getSetorId();
        if (setorUsuario != null && !ponto.getSetor().getId().equals(setorUsuario)) {
            throw new AccessDeniedException("Você não tem permissão para acessar pontos de outro setor.");
        }

        return ponto;
    }

    private void validarLimiaresPressao(BigDecimal normal, BigDecimal alerta, BigDecimal critica) {
        if (critica.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("A pressão crítica deve ser maior que zero.");
        }
        if (alerta.compareTo(critica) <= 0) {
            throw new BusinessRuleException("A pressão de alerta deve ser estritamente maior que a pressão crítica.");
        }
        if (normal.compareTo(alerta) <= 0) {
            throw new BusinessRuleException("A pressão de trabalho normal deve ser estritamente maior que a pressão de alerta.");
        }
    }

    private UUID resolverEmpresaId(UUID empresaIdInformado) {
        if (TenantContext.isSuperAdmin()) {
            if (empresaIdInformado == null) {
                throw new BusinessRuleException("SUPER_ADMIN deve informar o empresaId para esta operação.");
            }
            return empresaIdInformado;
        }
        return TenantContext.requireEmpresaId();
    }
}
