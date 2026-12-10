package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.EmpresaRequest;
import br.com.oxtrend.api.modules.identidade.dto.EmpresaResponse;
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
public class EmpresaService {

    private final EmpresaRepository empresaRepository;

    @Transactional
    public EmpresaResponse criar(EmpresaRequest request) {
        String cnpjLimpo = normalizarCnpj(request.cnpj());

        if (empresaRepository.existsByCnpj(cnpjLimpo)) {
            throw new BusinessRuleException("Já existe uma empresa cadastrada com o CNPJ informado.");
        }

        Empresa empresa = Empresa.builder()
                .nomeFantasia(request.nomeFantasia().trim())
                .razaoSocial(request.razaoSocial().trim())
                .cnpj(cnpjLimpo)
                .segmento(request.segmento())
                .ativo(true)
                .build();

        return EmpresaResponse.from(empresaRepository.saveAndFlush(empresa));
    }

    @Transactional(readOnly = true)
    public List<EmpresaResponse> listarTodas() {
        return empresaRepository.findAll()
                .stream()
                .map(EmpresaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmpresaResponse buscarPorId(UUID id) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));
        return EmpresaResponse.from(empresa);
    }

    @Transactional(readOnly = true)
    public EmpresaResponse buscarMinhaEmpresa() {
        UUID empresaId = TenantContext.requireEmpresaId();
        return buscarPorId(empresaId);
    }

    @Transactional
    public EmpresaResponse atualizar(UUID id, EmpresaRequest request) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));

        String cnpjLimpo = normalizarCnpj(request.cnpj());
        if (!empresa.getCnpj().equals(cnpjLimpo) && empresaRepository.existsByCnpj(cnpjLimpo)) {
            throw new BusinessRuleException("Já existe outra empresa cadastrada com este CNPJ.");
        }

        empresa.setNomeFantasia(request.nomeFantasia().trim());
        empresa.setRazaoSocial(request.razaoSocial().trim());
        empresa.setCnpj(cnpjLimpo);
        empresa.setSegmento(request.segmento());

        return EmpresaResponse.from(empresaRepository.save(empresa));
    }

    @Transactional
    public void alterarStatus(UUID id, boolean ativo) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));
        empresa.setAtivo(ativo);
        empresaRepository.save(empresa);
    }

    private String normalizarCnpj(String cnpj) {
        String digitos = cnpj.replaceAll("\\D", "");
        if (digitos.length() != 14) {
            throw new BusinessRuleException("CNPJ deve conter exatamente 14 dígitos numéricos.");
        }
        return digitos;
    }
}
