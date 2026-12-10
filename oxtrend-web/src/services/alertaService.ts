import { api } from './api';
import type { ContagemNaoLidasResponse, InboxNotificacaoResponse } from '../types/alerta';

export const alertaService = {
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
