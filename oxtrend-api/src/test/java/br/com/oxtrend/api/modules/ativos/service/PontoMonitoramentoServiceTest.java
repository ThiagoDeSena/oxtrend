package br.com.oxtrend.api.modules.ativos.service;

import br.com.oxtrend.api.modules.ativos.dto.PontoMonitoramentoRequest;
import br.com.oxtrend.api.modules.ativos.dto.PontoMonitoramentoResponse;
import br.com.oxtrend.api.modules.ativos.entity.PontoMonitoramento;
import br.com.oxtrend.api.modules.ativos.enums.TipoGas;
import br.com.oxtrend.api.modules.ativos.repository.PontoMonitoramentoRepository;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.modules.identidade.repository.SetorRepository;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PontoMonitoramentoServiceTest {

    @Mock
    private PontoMonitoramentoRepository pontoRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private SetorRepository setorRepository;

    @InjectMocks
    private PontoMonitoramentoService pontoService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void criarDeveRejeitarHierarquiaDePressaoInvalida() {
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), UUID.randomUUID());

        // pressaoAlerta (30) <= pressaoCritica (40) -> inválido
        PontoMonitoramentoRequest invalido = new PontoMonitoramentoRequest(
                null,
                UUID.randomUUID(),
                "Rede O2 UTI",
                "Leito 01",
                TipoGas.OXIGENIO_MEDICINAL,
                new BigDecimal("50.00"),
                new BigDecimal("150.00"),
                new BigDecimal("30.00"),
                new BigDecimal("40.00")
        );

        assertThatThrownBy(() -> pontoService.criar(invalido))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("pressão de alerta deve ser estritamente maior que a pressão crítica");

        verifyNoInteractions(pontoRepository);
    }

    @Test
    void criarDeveSalvarPontoComTenantDoAdminLogado() {
        UUID empresaId = UUID.randomUUID();
        UUID setorId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor setor = Setor.builder().id(setorId).empresa(empresa).nome("Centro Cirúrgico").ativo(true).build();

        when(empresaRepository.findById(empresaId)).thenReturn(Optional.of(empresa));
        when(setorRepository.findByIdAndEmpresaId(setorId, empresaId)).thenReturn(Optional.of(setor));
        when(pontoRepository.save(any(PontoMonitoramento.class))).thenAnswer(inv -> {
            PontoMonitoramento p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        PontoMonitoramentoRequest request = new PontoMonitoramentoRequest(
                UUID.randomUUID(), // Deve ser ignorado para ADMIN_EMPRESA
                setorId,
                " Manifold O2 Principal ",
                " Sala de Gases ",
                TipoGas.OXIGENIO_MEDICINAL,
                new BigDecimal("50.00"),
                new BigDecimal("180.00"),
                new BigDecimal("50.00"),
                new BigDecimal("25.00")
        );

        PontoMonitoramentoResponse response = pontoService.criar(request);

        assertThat(response.empresaId()).isEqualTo(empresaId);
        assertThat(response.setorNome()).isEqualTo("Centro Cirúrgico");
        assertThat(response.nomeIdentificacao()).isEqualTo("Manifold O2 Principal");
        assertThat(response.ativo()).isTrue();
    }

    @Test
    void operadorRestritoASetorNaoPodeBuscarPontoDeOutroSetor() {
        UUID empresaId = UUID.randomUUID();
        UUID setorOperador = UUID.randomUUID();
        UUID outroSetorId = UUID.randomUUID();
        UUID pontoOutroSetorId = UUID.randomUUID();

        SecurityTestUtils.mockOperador(UUID.randomUUID(), empresaId, setorOperador);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Setor outroSetor = Setor.builder().id(outroSetorId).empresa(empresa).nome("Laboratório").ativo(true).build();
        PontoMonitoramento pontoOutroSetor = PontoMonitoramento.builder()
                .id(pontoOutroSetorId)
                .empresa(empresa)
                .setor(outroSetor)
                .nomeIdentificacao("Argônio Lab")
                .tipoGas(TipoGas.ARGONIO)
                .ativo(true)
                .build();

        when(pontoRepository.findByIdAndEmpresaId(pontoOutroSetorId, empresaId))
                .thenReturn(Optional.of(pontoOutroSetor));

        assertThatThrownBy(() -> pontoService.buscarPorId(pontoOutroSetorId))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("outro setor");
    }

    @Test
    void operadorRestritoASetorDeveTerFiltroForcadoParaProprioSetorNaListagem() {
        UUID empresaId = UUID.randomUUID();
        UUID setorOperador = UUID.randomUUID();
        UUID setorTentativaInvasao = UUID.randomUUID();

        SecurityTestUtils.mockOperador(UUID.randomUUID(), empresaId, setorOperador);
        when(pontoRepository.findAllByEmpresaIdAndSetorIdAndAtivoTrue(empresaId, setorOperador))
                .thenReturn(List.of());

        pontoService.listarAtivos(null, setorTentativaInvasao);

        verify(pontoRepository).findAllByEmpresaIdAndSetorIdAndAtivoTrue(empresaId, setorOperador);
        verify(pontoRepository, never()).findAllByEmpresaIdAndSetorIdAndAtivoTrue(empresaId, setorTentativaInvasao);
    }
}
