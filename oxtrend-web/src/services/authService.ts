import { api } from './api';
import type {
  LoginRequest,
  LoginResponse,
  TrocarSenhaRequest,
  UsuarioAutenticado,
} from '../types/auth';

export const authService = {
  async login(payload: LoginRequest): Promise<LoginResponse> {
    const { data } = await api.post<LoginResponse>('/auth/login', payload);
    return data;
  },

  async trocarSenha(payload: TrocarSenhaRequest): Promise<LoginResponse> {
    const { data } = await api.post<LoginResponse>('/auth/trocar-senha', payload);
    return data;
  },

  async me(): Promise<UsuarioAutenticado> {
    const { data } = await api.get<UsuarioAutenticado>('/auth/me');
    return data;
  },
};
