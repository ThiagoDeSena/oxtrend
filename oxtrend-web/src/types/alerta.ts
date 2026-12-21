export type NivelSeveridade = 'INFO' | 'ALERTA' | 'CRITICO';
export type StatusIncidente = 'ABERTO' | 'RECONHECIDO' | 'RESOLVIDO';
export type CanalNotificacao = 'SISTEMA' | 'EMAIL' | 'WHATSAPP';
export type StatusEntregaNotificacao = 'PENDENTE' | 'ENVIADO' | 'LIDO' | 'FALHOU';

export interface NotificacaoResponse {
  id: string;
  empresaId: string;
  pontoMonitoramentoId: string;
  pontoMonitoramentoNome: string;
  setorId: string;
  setorNome: string;
  titulo: string;
  mensagem: string;
  nivelSeveridade: NivelSeveridade;
  statusIncidente: StatusIncidente;
  pressaoNoMomentoBar: number | null;
  leituraOrigemEm: string | null;
  reconhecidoPorNome: string | null;
  reconhecidoEm: string | null;
  resolvidoPorNome: string | null;
  resolvidoEm: string | null;
  createdAt: string;
}

export interface InboxNotificacaoResponse {
  destinatarioId: string;
  notificacaoId: string;
  pontoMonitoramentoId: string;
  pontoMonitoramentoNome: string;
  titulo: string;
  mensagem: string;
  nivelSeveridade: NivelSeveridade;
  statusIncidente: StatusIncidente;
  pressaoNoMomentoBar: number | null;
  canal: CanalNotificacao;
  statusEntrega: StatusEntregaNotificacao;
  lidoEm: string | null;
  createdAt: string;
}

export interface ContagemNaoLidasResponse {
  naoLidas: number;
}
