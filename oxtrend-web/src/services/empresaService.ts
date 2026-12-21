import { api } from './api';
import type { EmpresaRequest, EmpresaResponse } from '../types/empresa';

export const empresaService = {
  async listarTodas(): Promise<EmpresaResponse[]> {
    const { data } = await api.get<EmpresaResponse[]>('/empresas');
    return data;
  },

  async buscarMinha(): Promise<EmpresaResponse> {
    const { data } = await api.get<EmpresaResponse>('/empresas/minha');
    return data;
  },

  async criar(payload: EmpresaRequest): Promise<EmpresaResponse> {
    const { data } = await api.post<EmpresaResponse>('/empresas', payload);
    return data;
  },

  async atualizar(id: string, payload: EmpresaRequest): Promise<EmpresaResponse> {
    const { data } = await api.put<EmpresaResponse>(`/empresas/${id}`, payload);
    return data;
  },

  async alterarStatus(id: string, ativo: boolean): Promise<void> {
    await api.patch(`/empresas/${id}/status`, null, { params: { ativo } });
  },
};
