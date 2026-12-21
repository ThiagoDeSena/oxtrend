import { api } from './api';
import type { PontoMonitoramentoRequest, PontoMonitoramentoResponse } from '../types/ativos';

export const pontoService = {
  async listarAtivos(params?: {
    empresaId?: string | null;
    setorId?: string | null;
  }): Promise<PontoMonitoramentoResponse[]> {
    const query: Record<string, string> = {};
    if (params?.empresaId) query.empresaId = params.empresaId;
    if (params?.setorId) query.setorId = params.setorId;

    const { data } = await api.get<PontoMonitoramentoResponse[]>('/pontos-monitoramento', {
      params: query,
    });
    return data;
  },

  async criar(payload: PontoMonitoramentoRequest): Promise<PontoMonitoramentoResponse> {
    const { data } = await api.post<PontoMonitoramentoResponse>('/pontos-monitoramento', payload);
    return data;
  },

  async atualizar(
    id: string,
    payload: PontoMonitoramentoRequest
  ): Promise<PontoMonitoramentoResponse> {
    const { data } = await api.put<PontoMonitoramentoResponse>(
      `/pontos-monitoramento/${id}`,
      payload
    );
    return data;
  },

  async desativar(id: string): Promise<void> {
    await api.patch(`/pontos-monitoramento/${id}/desativar`);
  },
};
