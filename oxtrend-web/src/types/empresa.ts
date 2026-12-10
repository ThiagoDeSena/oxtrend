export type SegmentoEmpresa = 'HOSPITALAR' | 'INDUSTRIAL' | 'LABORATORIAL' | 'OUTRO';

export interface EmpresaResponse {
  id: string;
  nomeFantasia: string;
  razaoSocial: string;
  cnpj: string;
  segmento: SegmentoEmpresa;
  ativo: boolean;
  createdAt: string;
}
