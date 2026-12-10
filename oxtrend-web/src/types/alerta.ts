export type NivelSeveridade = 'INFO' | 'ALERTA' | 'CRITICO';
export type StatusIncidente = 'ABERTO' | 'RECONHECIDO' | 'RESOLVIDO';
export type CanalNotificacao = 'SISTEMA' | 'EMAIL' | 'WHATSAPP';
export type StatusEntregaNotificacao = 'PENDENTE' | 'ENVIADO' | 'LIDO' | 'FALHOU';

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
