import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import axios from 'axios';
import { authService } from '../services/authService';
import { empresaService } from '../services/empresaService';
import { SELECTED_EMPRESA_STORAGE_KEY, TOKEN_STORAGE_KEY } from '../services/api';
import type { LoginRequest, RoleUsuario, TrocarSenhaRequest, UsuarioAutenticado } from '../types/auth';
import type { EmpresaResponse } from '../types/empresa';
import type { ApiErrorResponse } from '../types/api';

interface AuthContextValue {
  usuario: UsuarioAutenticado | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  empresas: EmpresaResponse[];
  activeEmpresaId: string | null;
  activeEmpresaNome: string | null;
  setSelectedEmpresaId: (empresaId: string) => void;
  refreshEmpresas: () => Promise<void>;
  login: (payload: LoginRequest) => Promise<UsuarioAutenticado>;
  trocarSenha: (payload: TrocarSenhaRequest) => Promise<UsuarioAutenticado>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function parseUserFromPendingPasswordToken(token: string): UsuarioAutenticado | null {
  try {
    const [, payloadBase64] = token.split('.');
    if (!payloadBase64) return null;
    const base64 = payloadBase64.replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=');
    const decodedStr = new TextDecoder().decode(
      Uint8Array.from(atob(padded), (c) => c.charCodeAt(0))
    );
    const json = JSON.parse(decodedStr) as {
      sub?: string;
      uid?: string;
      eid?: string;
      sid?: string;
      role?: RoleUsuario;
      pwdChange?: boolean;
    };

    if (!json.uid || !json.sub || !json.role) return null;

    return {
      id: json.uid,
      empresaId: json.eid ?? null,
      setorId: json.sid ?? null,
      nome: json.sub,
      email: json.sub,
      role: json.role,
      precisaTrocarSenha: Boolean(json.pwdChange),
    };
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<UsuarioAutenticado | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [empresas, setEmpresas] = useState<EmpresaResponse[]>([]);
  const [selectedEmpresaId, setSelectedEmpresaIdState] = useState<string | null>(() =>
    localStorage.getItem(SELECTED_EMPRESA_STORAGE_KEY)
  );
  const [minhaEmpresaNome, setMinhaEmpresaNome] = useState<string | null>(null);

  const setSelectedEmpresaId = useCallback((empresaId: string) => {
    setSelectedEmpresaIdState(empresaId);
    localStorage.setItem(SELECTED_EMPRESA_STORAGE_KEY, empresaId);
  }, []);

  const carregarContextoEmpresa = useCallback(
    async (user: UsuarioAutenticado) => {
      if (user.precisaTrocarSenha) return;

      try {
        if (user.role === 'SUPER_ADMIN') {
          const lista = await empresaService.listarTodas();
          setEmpresas(lista);

          const ativas = lista.filter((e) => e.ativo);
          const listaBase = ativas.length > 0 ? ativas : lista;
          const salvo = localStorage.getItem(SELECTED_EMPRESA_STORAGE_KEY);
          const valido = listaBase.some((e) => e.id === salvo);

          if (salvo && valido) {
            setSelectedEmpresaIdState(salvo);
          } else if (listaBase.length > 0) {
            setSelectedEmpresaId(listaBase[0].id);
          } else {
            setSelectedEmpresaIdState(null);
          }
        } else {
          const minha = await empresaService.buscarMinha();
          setMinhaEmpresaNome(minha.nomeFantasia);
        }
      } catch {
        // Silencia erro de pré-carregamento; telas individuais tratam estados vazios
      }
    },
    [setSelectedEmpresaId]
  );

  const refreshEmpresas = useCallback(async () => {
    if (usuario) {
      await carregarContextoEmpresa(usuario);
    }
  }, [usuario, carregarContextoEmpresa]);

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(SELECTED_EMPRESA_STORAGE_KEY);
    setUsuario(null);
    setEmpresas([]);
    setSelectedEmpresaIdState(null);
    setMinhaEmpresaNome(null);
  }, []);

  useEffect(() => {
    let active = true;

    async function hydrate() {
      const token = localStorage.getItem(TOKEN_STORAGE_KEY);
      if (!token) {
        if (active) setIsLoading(false);
        return;
      }

      try {
        const me = await authService.me();
        if (!active) return;
        setUsuario(me);
        await carregarContextoEmpresa(me);
      } catch (err) {
        if (!active) return;

        // Se o token é válido mas o usuário ainda precisa trocar a senha no 1º acesso
        if (
          axios.isAxiosError<ApiErrorResponse>(err) &&
          err.response?.status === 403 &&
          err.response.data?.error === 'Password Change Required'
        ) {
          const pendingUser = parseUserFromPendingPasswordToken(token);
          if (pendingUser) {
            setUsuario({ ...pendingUser, precisaTrocarSenha: true });
            setIsLoading(false);
            return;
          }
        }

        localStorage.removeItem(TOKEN_STORAGE_KEY);
        setUsuario(null);
      } finally {
        if (active) setIsLoading(false);
      }
    }

    hydrate();
    return () => {
      active = false;
    };
  }, [carregarContextoEmpresa]);

  const login = useCallback(
    async (payload: LoginRequest): Promise<UsuarioAutenticado> => {
      const response = await authService.login(payload);
      localStorage.setItem(TOKEN_STORAGE_KEY, response.accessToken);
      setUsuario(response.usuario);
      await carregarContextoEmpresa(response.usuario);
      return response.usuario;
    },
    [carregarContextoEmpresa]
  );

  const trocarSenha = useCallback(
    async (payload: TrocarSenhaRequest): Promise<UsuarioAutenticado> => {
      const response = await authService.trocarSenha(payload);
      localStorage.setItem(TOKEN_STORAGE_KEY, response.accessToken);
      setUsuario(response.usuario);
      await carregarContextoEmpresa(response.usuario);
      return response.usuario;
    },
    [carregarContextoEmpresa]
  );

  const activeEmpresaId = useMemo(() => {
    if (!usuario) return null;
    return usuario.role === 'SUPER_ADMIN' ? selectedEmpresaId : usuario.empresaId;
  }, [usuario, selectedEmpresaId]);

  const activeEmpresaNome = useMemo(() => {
    if (!usuario) return null;
    if (usuario.role === 'SUPER_ADMIN') {
      return empresas.find((e) => e.id === selectedEmpresaId)?.nomeFantasia ?? null;
    }
    return minhaEmpresaNome;
  }, [usuario, empresas, selectedEmpresaId, minhaEmpresaNome]);

  const value = useMemo<AuthContextValue>(
    () => ({
      usuario,
      isAuthenticated: Boolean(usuario),
      isLoading,
      empresas,
      activeEmpresaId,
      activeEmpresaNome,
      setSelectedEmpresaId,
      refreshEmpresas,
      login,
      trocarSenha,
      logout,
    }),
    [
      usuario,
      isLoading,
      empresas,
      activeEmpresaId,
      activeEmpresaNome,
      setSelectedEmpresaId,
      refreshEmpresas,
      login,
      trocarSenha,
      logout,
    ]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth deve ser utilizado dentro de AuthProvider.');
  }
  return ctx;
}
