package br.com.oxtrend.api.modules.ativos.service;

import br.com.oxtrend.api.modules.ativos.dto.DispositivoRequest;
import br.com.oxtrend.api.modules.ativos.dto.DispositivoResponse;
import br.com.oxtrend.api.modules.ativos.entity.Dispositivo;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.enums.StatusConexao;
import br.com.oxtrend.api.modules.ativos.repository.DispositivoRepository;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DispositivoService {

    private final DispositivoRepository dispositivoRepository;
    private final EmpresaRepository empresaRepository;
    private final PontoMonitoramentoRepository pontoRepository;

    @Transactional
    public DispositivoResponse criar(DispositivoRequest request) {
        UUID empresaId = resolverEmpresaId(request.empresaId());
        String macNormalizado = normalizarMac(request.macAddress());

        if (dispositivoRepository.existsByMacAddress(macNormalizado)) {
            throw new BusinessRuleException("Já existe um dispositivo cadastrado com o MAC Address informado.");
        }

        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));

        if (!empresa.isAtivo()) {
            throw new BusinessRuleException("Não é possível cadastrar dispositivo em empresa inativa.");
        }

        PontoMonitoramento ponto = null;
        if (request.pontoMonitoramentoId() != null) {
            ponto = validarEPegarPontoLivre(request.pontoMonitoramentoId(), empresaId, null);
        }

        Dispositivo dispositivo = Dispositivo.builder()
                .empresa(empresa)
                .pontoMonitoramento(ponto)
                .macAddress(macNormalizado)
                .versaoFirmware(request.versaoFirmware() != null ? request.versaoFirmware().trim() : null)
                .statusConexao(StatusConexao.OFFLINE)
                .ativo(true)
                .build();

        return DispositivoResponse.from(dispositivoRepository.save(dispositivo));
    }

    @Transactional(readOnly = true)
    public List<DispositivoResponse> listarAtivos(UUID empresaIdParam) {
        UUID empresaId = resolverEmpresaId(empresaIdParam);
        return dispositivoRepository.findAllByEmpresaIdAndAtivoTrue(empresaId)
                .stream()
                .map(DispositivoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DispositivoResponse buscarPorId(UUID id) {
        return DispositivoResponse.from(buscarComEscopo(id));
    }

    @Transactional
    public DispositivoResponse vincularPonto(UUID dispositivoId, UUID pontoMonitoramentoId) {
        Dispositivo dispositivo = buscarComEscopo(dispositivoId);
        if (!dispositivo.isAtivo()) {
            throw new BusinessRuleException("Não é possível vincular um dispositivo inativo.");
        }

        PontoMonitoramento ponto = validarEPegarPontoLivre(
                pontoMonitoramentoId,
                dispositivo.getEmpresa().getId(),
                dispositivo.getId()
        );

        dispositivo.setPontoMonitoramento(ponto);
        return DispositivoResponse.from(dispositivoRepository.save(dispositivo));
    }

    @Transactional
    public DispositivoResponse desvincularPonto(UUID dispositivoId) {
        Dispositivo dispositivo = buscarComEscopo(dispositivoId);
        dispositivo.setPontoMonitoramento(null);
        return DispositivoResponse.from(dispositivoRepository.save(dispositivo));
    }

    @Transactional
    public void desativar(UUID dispositivoId) {
        Dispositivo dispositivo = buscarComEscopo(dispositivoId);
        dispositivo.setAtivo(false);
        dispositivo.setStatusConexao(StatusConexao.OFFLINE);
        // Libera o vínculo 1:1 para permitir substituição imediata por um hardware reserva
        dispositivo.setPontoMonitoramento(null);
        dispositivoRepository.save(dispositivo);
    }

    private PontoMonitoramento validarEPegarPontoLivre(UUID pontoId, UUID empresaId, UUID dispositivoAtualId) {
        PontoMonitoramento ponto = pontoRepository.findByIdAndEmpresaId(pontoId, empresaId)
                .orElseThrow(() -> new BusinessRuleException("Ponto de monitoramento não encontrado para esta empresa."));

        if (!ponto.isAtivo()) {
            throw new BusinessRuleException("Não é possível vincular hardware a um ponto de monitoramento inativo.");
        }

        dispositivoRepository.findByPontoMonitoramentoId(pontoId).ifPresent(existente -> {
            if (!existente.getId().equals(dispositivoAtualId)) {
                throw new BusinessRuleException(
                        "Este ponto de monitoramento já está vinculado ao dispositivo " + existente.getMacAddress() + "."
                );
            }
        });

        return ponto;
    }

    private Dispositivo buscarComEscopo(UUID id) {
        if (TenantContext.isSuperAdmin()) {
            return dispositivoRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Dispositivo não encontrado."));
        }
        return dispositivoRepository.findByIdAndEmpresaId(id, TenantContext.requireEmpresaId())
                .orElseThrow(() -> new ResourceNotFoundException("Dispositivo não encontrado."));
    }

    private String normalizarMac(String macAddress) {
        return macAddress.trim().toUpperCase();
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
