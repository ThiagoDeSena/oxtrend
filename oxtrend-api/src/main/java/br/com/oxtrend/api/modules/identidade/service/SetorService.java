package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.SetorRequest;
import br.com.oxtrend.api.modules.identidade.dto.SetorResponse;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.modules.identidade.repository.SetorRepository;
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
public class SetorService {

    private final SetorRepository setorRepository;
    private final EmpresaRepository empresaRepository;

    @Transactional
    public SetorResponse criar(SetorRequest request) {
        UUID empresaId = resolverEmpresaId(request.empresaId());

        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));

        if (!empresa.isAtivo()) {
            throw new BusinessRuleException("Não é possível criar setor em uma empresa inativa.");
        }

        Setor setor = Setor.builder()
                .empresa(empresa)
                .nome(request.nome().trim())
                .centroDeCusto(request.centroDeCusto() != null ? request.centroDeCusto().trim() : null)
                .ativo(true)
                .build();

        return SetorResponse.from(setorRepository.save(setor));
    }

    @Transactional(readOnly = true)
    public List<SetorResponse> listarAtivos(UUID empresaIdParam) {
        UUID empresaId = resolverEmpresaId(empresaIdParam);
        return setorRepository.findAllByEmpresaIdAndAtivoTrue(empresaId)
                .stream()
                .map(SetorResponse::from)
                .toList();
    }

    @Transactional
    public SetorResponse atualizar(UUID id, SetorRequest request) {
        Setor setor = buscarSetorComEscopo(id);
        setor.setNome(request.nome().trim());
        setor.setCentroDeCusto(request.centroDeCusto() != null ? request.centroDeCusto().trim() : null);
        return SetorResponse.from(setorRepository.save(setor));
    }

    @Transactional
    public void desativar(UUID id) {
        Setor setor = buscarSetorComEscopo(id);
        setor.setAtivo(false);
        setorRepository.save(setor);
    }

    private Setor buscarSetorComEscopo(UUID id) {
        if (TenantContext.isSuperAdmin()) {
            return setorRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado."));
        }
        return setorRepository.findByIdAndEmpresaId(id, TenantContext.requireEmpresaId())
                .orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado."));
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
