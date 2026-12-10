package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.SetorRequest;
import br.com.oxtrend.api.modules.identidade.dto.SetorResponse;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.modules.identidade.repository.SetorRepository;
import br.com.oxtrend.api.security.SecurityTestUtils;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SetorServiceTest {

    @Mock
    private SetorRepository setorRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @InjectMocks
    private SetorService setorService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void criarPorAdminEmpresaDeveIgnorarEmpresaIdFalsoEUsarTenantContext() {
        UUID tenantRealId = UUID.randomUUID();
        UUID tenantInvasorId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), tenantRealId);

        Empresa tenantReal = Empresa.builder().id(tenantRealId).ativo(true).build();
        when(empresaRepository.findById(tenantRealId)).thenReturn(Optional.of(tenantReal));
        when(setorRepository.save(any(Setor.class))).thenAnswer(inv -> {
            Setor s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        // Admin envia empresaId de outro hospital tentando burlar (IDOR)
        SetorResponse response = setorService.criar(new SetorRequest(tenantInvasorId, " UTI Neonatal ", "CC-01"));

        assertThat(response.empresaId()).isEqualTo(tenantRealId);
        assertThat(response.nome()).isEqualTo("UTI Neonatal");
        verify(empresaRepository, never()).findById(tenantInvasorId);
    }

    @Test
    void criarPorSuperAdminSemInformarEmpresaIdDeveLancarBusinessRuleException() {
        SecurityTestUtils.mockSuperAdmin(UUID.randomUUID());

        assertThatThrownBy(() -> setorService.criar(new SetorRequest(null, "UTI Adulto", null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("SUPER_ADMIN deve informar o empresaId");
    }

    @Test
    void desativarPorAdminEmpresaNaoDeveAfetarSetorDeOutroHospital() {
        UUID tenantId = UUID.randomUUID();
        UUID setorOutroTenantId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), tenantId);

        when(setorRepository.findByIdAndEmpresaId(setorOutroTenantId, tenantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> setorService.desativar(setorOutroTenantId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
