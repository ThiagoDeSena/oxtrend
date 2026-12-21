import { api } from './api';
import type { DispositivoRequest, DispositivoResponse } from '../types/ativos';

export const dispositivoService = {
  async listarAtivos(empresaId?: string | null): Promise<DispositivoResponse[]> {
    const params = empresaId ? { empresaId } : undefined;
    const { data } = await api.get<DispositivoResponse[]>('/dispositivos', { params });
    return data;
  },

  async criar(payload: DispositivoRequest): Promise<DispositivoResponse> {
    const { data } = await api.post<DispositivoResponse>('/dispositivos', payload);
    return data;
  },

  async vincularPonto(
    dispositivoId: string,
    pontoMonitoramentoId: string
  ): Promise<DispositivoResponse> {
    const { data } = await api.patch<DispositivoResponse>(
      `/dispositivos/${dispositivoId}/vincular`,
      { pontoMonitoramentoId }
    );
    return data;
  },

  async desvincularPonto(dispositivoId: string): Promise<DispositivoResponse> {
    const { data } = await api.patch<DispositivoResponse>(
      `/dispositivos/${dispositivoId}/desvincular`
    );
    return data;
  },

  async desativar(dispositivoId: string): Promise<void> {
    await api.patch(`/dispositivos/${dispositivoId}/desativar`);
  },
};
