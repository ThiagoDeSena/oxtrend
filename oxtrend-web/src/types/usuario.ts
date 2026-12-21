import type { RoleUsuario } from './auth';

export interface UsuarioCreateRequest {
  empresaId?: string | null;
  setorId?: string | null;
  nome: string;
  email: string;
  telefoneE164?: string | null;
  senhaTemporaria: string;
  role: RoleUsuario;
  recebeAlertas: boolean;
}

export interface UsuarioResponse {
  id: string;
  empresaId: string | null;
  setorId: string | null;
  setorNome: string | null;
  nome: string;
  email: string;
  telefoneE164: string | null;
  role: RoleUsuario;
  recebeAlertas: boolean;
  precisaTrocarSenha: boolean;
  ativo: boolean;
}
