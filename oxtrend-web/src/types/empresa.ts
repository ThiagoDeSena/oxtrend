export type SegmentoEmpresa = 'HOSPITALAR' | 'INDUSTRIAL' | 'LABORATORIAL' | 'OUTRO';

export interface EmpresaRequest {
  nomeFantasia: string;
  razaoSocial: string;
  cnpj: string;
  segmento: SegmentoEmpresa;
}

export interface EmpresaResponse {
  id: string;
  nomeFantasia: string;
  razaoSocial: string;
  cnpj: string;
  segmento: SegmentoEmpresa;
  ativo: boolean;
  createdAt: string;
}
