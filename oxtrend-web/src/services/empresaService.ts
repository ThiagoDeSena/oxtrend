import { api } from './api';
import type { EmpresaResponse } from '../types/empresa';

export const empresaService = {
  async listarTodas(): Promise<EmpresaResponse[]> {
    const { data } = await api.get<EmpresaResponse[]>('/empresas');
    return data;
  },

  async buscarMinha(): Promise<EmpresaResponse> {
    const { data } = await api.get<EmpresaResponse>('/empresas/minha');
    return data;
  },
};
