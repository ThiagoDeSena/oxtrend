import { api } from './api';
import type {
  ContagemNaoLidasResponse,
  InboxNotificacaoResponse,
  NotificacaoResponse,
  StatusIncidente,
} from '../types/alerta';

export const alertaService = {
  async listarIncidentes(params?: {
    empresaId?: string | null;
    status?: StatusIncidente;
  }): Promise<NotificacaoResponse[]> {
    const query: Record<string, string> = {};
    if (params?.empresaId) query.empresaId = params.empresaId;
    if (params?.status) query.status = params.status;

    const { data } = await api.get<NotificacaoResponse[]>('/alertas', { params: query });
    return data;
  },

  async reconhecer(notificacaoId: string): Promise<NotificacaoResponse> {
    const { data } = await api.patch<NotificacaoResponse>(`/alertas/${notificacaoId}/reconhecer`);
    return data;
  },

  async resolver(notificacaoId: string): Promise<NotificacaoResponse> {
    const { data } = await api.patch<NotificacaoResponse>(`/alertas/${notificacaoId}/resolver`);
    return data;
  },

  async listarMinhaInbox(): Promise<InboxNotificacaoResponse[]> {
    const { data } = await api.get<InboxNotificacaoResponse[]>('/alertas/inbox');
    return data;
  },

  async contarNaoLidas(): Promise<number> {
    const { data } = await api.get<ContagemNaoLidasResponse>('/alertas/inbox/nao-lidas/contagem');
    return data.naoLidas;
  },

  async marcarComoLida(destinatarioId: string): Promise<void> {
    await api.patch(`/alertas/inbox/${destinatarioId}/lida`);
  },
};
