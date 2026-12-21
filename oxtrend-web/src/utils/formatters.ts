import type { SegmentoEmpresa } from '../types/empresa';
import type { TipoGas } from '../types/telemetria';

export const TIPO_GAS_LABELS: Record<TipoGas, string> = {
  OXIGENIO_MEDICINAL: 'Oxigênio Medicinal (O₂)',
  OXIGENIO_INDUSTRIAL: 'Oxigênio Industrial (O₂)',
  ARGONIO: 'Argônio (Ar)',
  NITROGENIO: 'Nitrogênio (N₂)',
  DIOXIDO_CARBONO: 'Dióxido de Carbono (CO₂)',
  ACETILENO: 'Acetileno (C₂H₂)',
  AR_COMPRIMIDO: 'Ar Comprimido',
  MISTURA_SOLDA: 'Mistura de Solda',
  HEXAFLUORETO_ENXOFRE: 'Hexafluoreto de Enxofre (SF₆)',
  HELIO: 'Hélio (He)',
  MIG_MAG_CARBONO: 'MIG/MAG Carbono (Ar + CO₂)',
  MIG_MAG_INOX: 'MIG/MAG Inox (Ar + O₂/CO₂)',
  TIG_ALUMINIO_ESPESSURAS: 'TIG Alumínio (Ar + He)',
  OXI_COMBUSTIVEL: 'Oxicombustível (O₂ + C₂H₂)',
};

export function formatNumber(value: number | null | undefined, decimals = 1): string {
  if (value === null || value === undefined || Number.isNaN(value)) return '—';
  return value.toLocaleString('pt-BR', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  });
}

export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '—';
  return new Date(iso).toLocaleString('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatShortTime(iso: string, includeDate = false): string {
  const date = new Date(iso);
  if (includeDate) {
    return date.toLocaleString('pt-BR', {
      day: '2-digit',
      month: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    });
  }
  return date.toLocaleTimeString('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatRelativeTime(iso: string | null | undefined): string {
  if (!iso) return 'Sem comunicação';
  const diffSec = Math.floor((Date.now() - new Date(iso).getTime()) / 1000);

  if (diffSec < 0) return 'agora mesmo';
  if (diffSec < 60) return `há ${diffSec}s`;

  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `há ${diffMin} min`;

  const diffHours = Math.floor(diffMin / 60);
  if (diffHours < 24) return `há ${diffHours}h`;

  const diffDays = Math.floor(diffHours / 24);
  return `há ${diffDays}d`;
}

export const SEGMENTO_EMPRESA_LABELS: Record<SegmentoEmpresa, string> = {
  HOSPITALAR: 'Hospitalar',
  INDUSTRIAL: 'Industrial',
  LABORATORIAL: 'Laboratorial',
  OUTRO: 'Outro',
};

export function formatCnpj(cnpj: string | null | undefined): string {
  if (!cnpj) return '—';
  const digits = cnpj.replace(/\D/g, '');
  if (digits.length !== 14) return cnpj;
  return digits.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5');
}

export function formatDateOnly(isoDate: string | null | undefined): string {
  if (!isoDate) return '—';
  const [year, month, day] = isoDate.split('-');
  if (!year || !month || !day) return isoDate;
  return `${day}/${month}/${year}`;
}
