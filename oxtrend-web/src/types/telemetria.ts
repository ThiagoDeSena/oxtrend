export type TipoGas =
  | 'OXIGENIO_MEDICINAL'
  | 'OXIGENIO_INDUSTRIAL'
  | 'ARGONIO'
  | 'NITROGENIO'
  | 'DIOXIDO_CARBONO'
  | 'ACETILENO'
  | 'AR_COMPRIMIDO'
  | 'MISTURA_SOLDA'
  | 'HEXAFLUORETO_ENXOFRE'
  | 'HELIO'
  | 'MIG_MAG_CARBONO'
  | 'MIG_MAG_INOX'
  | 'TIG_ALUMINIO_ESPESSURAS'
  | 'OXI_COMBUSTIVEL';

export type StatusConexao = 'ONLINE' | 'OFFLINE' | 'MANUTENCAO';
export type StatusOperacional = 'NORMAL' | 'ALERTA' | 'CRITICO' | 'SEM_DADOS';

export interface DashboardPontoCardResponse {
  pontoMonitoramentoId: string;
  nomeIdentificacao: string;
  localizacaoEspecifica: string | null;
  setorId: string;
  setorNome: string;
  tipoGas: TipoGas;
  capacidadeNominalLitros: number;
  pressaoTrabalhoNormalBar: number;
  pressaoAlertaBar: number;
  pressaoCriticaBar: number;
  dispositivoId: string | null;
  macAddress: string | null;
  statusConexao: StatusConexao | null;
  ultimaComunicacao: string | null;
  pressaoAtualBar: number | null;
  nivelCalculadoPct: number | null;
  temperaturaCelsius: number | null;
  bateriaOuTensaoVolts: number | null;
  rssiDbm: number | null;
  ultimaLeituraEm: string | null;
  statusOperacional: StatusOperacional;
}

export interface LeituraPontoResponse {
  id: number;
  pressaoAtualBar: number;
  nivelCalculadoPct: number;
  temperaturaCelsius: number | null;
  bateriaOuTensaoVolts: number | null;
  rssiDbm: number | null;
  timestampLeitura: string;
}

export interface SerieTemporalResponse {
  pontoMonitoramentoId: string;
  pontoMonitoramentoNome: string;
  setorNome: string;
  tipoGas: TipoGas;
  capacidadeNominalLitros: number;
  pressaoTrabalhoNormalBar: number;
  pressaoAlertaBar: number;
  pressaoCriticaBar: number;
  inicio: string;
  fim: string;
  totalLeituras: number;
  leituras: LeituraPontoResponse[];
}
