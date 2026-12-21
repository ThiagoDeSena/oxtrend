import { api } from './api';
import type { UsuarioCreateRequest, UsuarioResponse } from '../types/usuario';

export const usuarioService = {
  async listarAtivos(empresaId?: string | null): Promise<UsuarioResponse[]> {
    const params = empresaId ? { empresaId } : undefined;
    const { data } = await api.get<UsuarioResponse[]>('/usuarios', { params });
    return data;
  },

  async criar(payload: UsuarioCreateRequest): Promise<UsuarioResponse> {
    const { data } = await api.post<UsuarioResponse>('/usuarios', payload);
    return data;
  },

  async desativar(id: string): Promise<void> {
    await api.patch(`/usuarios/${id}/desativar`);
  },
};
