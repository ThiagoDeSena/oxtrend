import { api } from './api';
import type { DashboardPontoCardResponse, SerieTemporalResponse } from '../types/telemetria';

export const telemetriaService = {
  async listarDashboard(params?: {
    empresaId?: string | null;
    setorId?: string | null;
  }): Promise<DashboardPontoCardResponse[]> {
    const query: Record<string, string> = {};
    if (params?.empresaId) query.empresaId = params.empresaId;
    if (params?.setorId) query.setorId = params.setorId;

    const { data } = await api.get<DashboardPontoCardResponse[]>('/telemetria/dashboard', {
      params: query,
    });
    return data;
  },

  async buscarSerieTemporal(
    pontoMonitoramentoId: string,
    params?: { inicio?: string; fim?: string }
  ): Promise<SerieTemporalResponse> {
    const { data } = await api.get<SerieTemporalResponse>(
      `/telemetria/pontos/${pontoMonitoramentoId}/serie-temporal`,
      { params }
    );
    return data;
  },
};
