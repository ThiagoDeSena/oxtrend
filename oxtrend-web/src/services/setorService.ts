import { api } from './api';
import type { SetorResponse } from '../types/setor';

export const setorService = {
  async listarAtivos(empresaId?: string | null): Promise<SetorResponse[]> {
    const params = empresaId ? { empresaId } : undefined;
    const { data } = await api.get<SetorResponse[]>('/setores', { params });
    return data;
  },
};
