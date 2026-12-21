import { api } from './api';
import type { RegistrarTrocaCilindroRequest, TrocaCilindroResponse } from '../types/ativos';

export const trocaCilindroService = {
  async registrarTroca(payload: RegistrarTrocaCilindroRequest): Promise<TrocaCilindroResponse> {
    const { data } = await api.post<TrocaCilindroResponse>('/trocas-cilindro', payload);
    return data;
  },

  async listarHistorico(pontoMonitoramentoId: string): Promise<TrocaCilindroResponse[]> {
    const { data } = await api.get<TrocaCilindroResponse[]>(
      `/trocas-cilindro/ponto/${pontoMonitoramentoId}/historico`
    );
    return data;
  },
};
