package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.EmpresaRequest;
import br.com.oxtrend.api.modules.identidade.dto.EmpresaResponse;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.enums.SegmentoEmpresa;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock
    private EmpresaRepository empresaRepository;

    @InjectMocks
    private EmpresaService empresaService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void criarDeveLimparMascaraDoCnpjESalvarEmpresaAtiva() {
        EmpresaRequest request = new EmpresaRequest(
                " Hospital Regional ",
                " Hospital Regional S.A. ",
                "12.345.678/0001-90",
                SegmentoEmpresa.HOSPITALAR
        );

        when(empresaRepository.existsByCnpj("12345678000190")).thenReturn(false);
        when(empresaRepository.saveAndFlush(any(Empresa.class))).thenAnswer(inv -> {
            Empresa e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        EmpresaResponse response = empresaService.criar(request);

        assertThat(response.id()).isNotNull();
        assertThat(response.cnpj()).isEqualTo("12345678000190");
        assertThat(response.nomeFantasia()).isEqualTo("Hospital Regional");
        assertThat(response.ativo()).isTrue();
    }

    @Test
    void criarDeveRejeitarCnpjComTamanhoInvalido() {
        EmpresaRequest request = new EmpresaRequest(
                "Hospital",
                "Hospital Ltda",
                "123.456",
                SegmentoEmpresa.HOSPITALAR
        );

        assertThatThrownBy(() -> empresaService.criar(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("14 dígitos");
    }

    @Test
    void buscarMinhaEmpresaDeveRetornarApenasEmpresaDoTenantLogado() {
        UUID empresaId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        Empresa empresa = Empresa.builder()
                .id(empresaId)
                .nomeFantasia("Hospital São José")
                .razaoSocial("Hospital São José")
                .cnpj("11222333000144")
                .segmento(SegmentoEmpresa.HOSPITALAR)
                .ativo(true)
                .build();

        when(empresaRepository.findById(empresaId)).thenReturn(Optional.of(empresa));

        EmpresaResponse response = empresaService.buscarMinhaEmpresa();

        assertThat(response.id()).isEqualTo(empresaId);
    }

    @Test
    void buscarMinhaEmpresaDeveBloquearSuperAdminSemTenant() {
        SecurityTestUtils.mockSuperAdmin(UUID.randomUUID());

        assertThatThrownBy(() -> empresaService.buscarMinhaEmpresa())
                .isInstanceOf(AccessDeniedException.class);
    }
}
