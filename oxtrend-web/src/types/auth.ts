export type RoleUsuario = 'SUPER_ADMIN' | 'ADMIN_EMPRESA' | 'OPERADOR';

export interface UsuarioAutenticado {
  id: string;
  empresaId: string | null;
  setorId: string | null;
  nome: string;
  email: string;
  role: RoleUsuario;
  precisaTrocarSenha: boolean;
}

export interface LoginRequest {
  email: string;
  senha: string;
}

export interface TrocarSenhaRequest {
  senhaAtual: string;
  novaSenha: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  usuario: UsuarioAutenticado;
}
