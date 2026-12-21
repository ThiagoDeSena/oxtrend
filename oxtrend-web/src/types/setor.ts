export interface SetorRequest {
  empresaId?: string | null;
  nome: string;
  centroDeCusto?: string | null;
}

export interface SetorResponse {
  id: string;
  empresaId: string;
  nome: string;
  centroDeCusto: string | null;
  ativo: boolean;
}
