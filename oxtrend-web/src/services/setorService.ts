import { api } from './api';
import type { SetorRequest, SetorResponse } from '../types/setor';

export const setorService = {
  async listarAtivos(empresaId?: string | null): Promise<SetorResponse[]> {
    const params = empresaId ? { empresaId } : undefined;
    const { data } = await api.get<SetorResponse[]>('/setores', { params });
    return data;
  },

  async criar(payload: SetorRequest): Promise<SetorResponse> {
    const { data } = await api.post<SetorResponse>('/setores', payload);
    return data;
  },

  async atualizar(id: string, payload: SetorRequest): Promise<SetorResponse> {
    const { data } = await api.put<SetorResponse>(`/setores/${id}`, payload);
    return data;
  },

  async desativar(id: string): Promise<void> {
    await api.patch(`/setores/${id}/desativar`);
  },
};
