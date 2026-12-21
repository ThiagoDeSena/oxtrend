import type { StatusConexao, TipoGas } from './telemetria';

export interface PontoMonitoramentoRequest {
  empresaId?: string | null;
  setorId: string;
  nomeIdentificacao: string;
  localizacaoEspecifica?: string | null;
  tipoGas: TipoGas;
  capacidadeNominalLitros: number;
  pressaoTrabalhoNormalBar: number;
  pressaoAlertaBar: number;
  pressaoCriticaBar: number;
}

export interface PontoMonitoramentoResponse {
  id: string;
  empresaId: string;
  setorId: string;
  setorNome: string;
  nomeIdentificacao: string;
  localizacaoEspecifica: string | null;
  tipoGas: TipoGas;
  capacidadeNominalLitros: number;
  pressaoTrabalhoNormalBar: number;
  pressaoAlertaBar: number;
  pressaoCriticaBar: number;
  ativo: boolean;
}

export interface DispositivoRequest {
  empresaId?: string | null;
  pontoMonitoramentoId?: string | null;
  macAddress: string;
  versaoFirmware?: string | null;
}

export interface DispositivoResponse {
  id: string;
  empresaId: string;
  pontoMonitoramentoId: string | null;
  pontoMonitoramentoNome: string | null;
  macAddress: string;
  versaoFirmware: string | null;
  statusConexao: StatusConexao;
  ultimaComunicacao: string | null;
  ativo: boolean;
}

export interface RegistrarTrocaCilindroRequest {
  pontoMonitoramentoId: string;
  numeroSerieCilindro: string;
  fornecedorGas?: string | null;
  dataValidadeTesteHidrostatico?: string | null;
  pressaoInicialMedidaBar: number;
  pressaoFinalRetiradaBar?: number | null;
  dataInstalacao?: string | null;
  observacoes?: string | null;
}

export interface TrocaCilindroResponse {
  id: string;
  empresaId: string;
  pontoMonitoramentoId: string;
  pontoMonitoramentoNome: string;
  trocadoPorUsuarioId: string | null;
  trocadoPorUsuarioNome: string | null;
  numeroSerieCilindro: string;
  fornecedorGas: string | null;
  dataValidadeTesteHidrostatico: string | null;
  pressaoInicialMedidaBar: number;
  pressaoFinalRetiradaBar: number | null;
  dataInstalacao: string;
  dataRetirada: string | null;
  observacoes: string | null;
}
