import axios from 'axios';
import type { ApiErrorResponse } from '../types/api';

export const TOKEN_STORAGE_KEY = '@oxtrend:accessToken';
export const SELECTED_EMPRESA_STORAGE_KEY = '@oxtrend:selectedEmpresaId';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

api.interceptors.request.use((config) => {
  const url = config.url ?? '';
  // Nunca envia JWT antigo na rota pública de login
  if (url.includes('/auth/login')) {
    return config;
  }

  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError<ApiErrorResponse>(error)) {
      const status = error.response?.status;
      const apiError = error.response?.data?.error;
      const requestUrl = error.config?.url ?? '';

      if (status === 401 && !requestUrl.includes('/auth/login')) {
        localStorage.removeItem(TOKEN_STORAGE_KEY);
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }

      if (
        status === 403 &&
        apiError === 'Password Change Required' &&
        window.location.pathname !== '/trocar-senha'
      ) {
        window.location.href = '/trocar-senha';
      }
    }

    return Promise.reject(error);
  }
);

export function getApiErrorMessage(error: unknown, fallback = 'Ocorreu um erro inesperado.'): string {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    const data = error.response?.data;
    if (data?.fieldErrors) {
      const firstFieldMsg = Object.values(data.fieldErrors)[0];
      if (firstFieldMsg) return firstFieldMsg;
    }
    if (data?.message) {
      return data.message;
    }
    if (!error.response) {
      return 'Não foi possível conectar ao servidor. Verifique se a API OxTrend está rodando.';
    }
  }
  return fallback;
}
