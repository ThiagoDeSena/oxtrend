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
import br.com.oxtrend.api.security.SecurityTestUtils;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispositivoServiceTest {

    @Mock
    private DispositivoRepository dispositivoRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private PontoMonitoramentoRepository pontoRepository;

    @InjectMocks
    private DispositivoService dispositivoService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void criarDeveNormalizarMacParaMaiusculasECadastrarEmEstoque() {
        UUID empresaId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        when(dispositivoRepository.existsByMacAddress("AA:BB:CC:11:22:33")).thenReturn(false);
        when(empresaRepository.findById(empresaId)).thenReturn(Optional.of(empresa));
        when(dispositivoRepository.save(any(Dispositivo.class))).thenAnswer(inv -> {
            Dispositivo d = inv.getArgument(0);
            d.setId(UUID.randomUUID());
            return d;
        });

        DispositivoResponse response = dispositivoService.criar(
                new DispositivoRequest(null, null, " aa:bb:cc:11:22:33 ", " v1.2.0 ")
        );

        assertThat(response.macAddress()).isEqualTo("AA:BB:CC:11:22:33");
        assertThat(response.versaoFirmware()).isEqualTo("v1.2.0");
        assertThat(response.statusConexao()).isEqualTo(StatusConexao.OFFLINE);
        assertThat(response.pontoMonitoramentoId()).isNull();
    }

    @Test
    void vincularPontoDeveBloquearQuandoPontoJaEstiverOcupadoPorOutroEsp32() {
        UUID empresaId = UUID.randomUUID();
        UUID dispNovoId = UUID.randomUUID();
        UUID dispAntigoId = UUID.randomUUID();
        UUID pontoId = UUID.randomUUID();

        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        Dispositivo dispNovo = Dispositivo.builder().id(dispNovoId).empresa(empresa).ativo(true).build();
        Dispositivo dispAntigo = Dispositivo.builder().id(dispAntigoId).empresa(empresa).macAddress("11:22:33:44:55:66").ativo(true).build();
        PontoMonitoramento ponto = PontoMonitoramento.builder().id(pontoId).empresa(empresa).ativo(true).build();

        when(dispositivoRepository.findByIdAndEmpresaId(dispNovoId, empresaId)).thenReturn(Optional.of(dispNovo));
        when(pontoRepository.findByIdAndEmpresaId(pontoId, empresaId)).thenReturn(Optional.of(ponto));
        when(dispositivoRepository.findByPontoMonitoramentoId(pontoId)).thenReturn(Optional.of(dispAntigo));

        assertThatThrownBy(() -> dispositivoService.vincularPonto(dispNovoId, pontoId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("11:22:33:44:55:66");
    }

    @Test
    void desativarDeveLiberarVinculo1Para1EMarcarOffline() {
        UUID empresaId = UUID.randomUUID();
        UUID dispId = UUID.randomUUID();
        SecurityTestUtils.mockAdminEmpresa(UUID.randomUUID(), empresaId);

        Empresa empresa = Empresa.builder().id(empresaId).ativo(true).build();
        PontoMonitoramento ponto = PontoMonitoramento.builder().id(UUID.randomUUID()).empresa(empresa).ativo(true).build();
        Dispositivo disp = Dispositivo.builder()
                .id(dispId)
                .empresa(empresa)
                .pontoMonitoramento(ponto)
                .statusConexao(StatusConexao.ONLINE)
                .ativo(true)
                .build();

        when(dispositivoRepository.findByIdAndEmpresaId(dispId, empresaId)).thenReturn(Optional.of(disp));

        dispositivoService.desativar(dispId);

        assertThat(disp.isAtivo()).isFalse();
        assertThat(disp.getStatusConexao()).isEqualTo(StatusConexao.OFFLINE);
        assertThat(disp.getPontoMonitoramento()).isNull();
        verify(dispositivoRepository).save(disp);
    }
}
