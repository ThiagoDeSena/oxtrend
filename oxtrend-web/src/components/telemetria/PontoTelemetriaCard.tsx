import {
  Activity,
  AlertTriangle,
  Battery,
  CheckCircle2,
  Clock,
  Cpu,
  MapPin,
  ShieldAlert,
  Signal,
  Thermometer,
  Wifi,
  WifiOff,
} from 'lucide-react';
import type { DashboardPontoCardResponse, StatusOperacional } from '../../types/telemetria';
import { formatNumber, formatRelativeTime, TIPO_GAS_LABELS } from '../../utils/formatters';

interface PontoTelemetriaCardProps {
  card: DashboardPontoCardResponse;
  onSelect: (card: DashboardPontoCardResponse) => void;
}

const STATUS_STYLE: Record<
  StatusOperacional,
  {
    label: string;
    border: string;
    badge: string;
    bar: string;
    valueText: string;
    icon: typeof CheckCircle2;
  }
> = {
  CRITICO: {
    label: 'CRÍTICO',
    border: 'border-rose-300 ring-1 ring-rose-200',
    badge: 'bg-rose-100 text-rose-800 border-rose-200',
    bar: 'bg-rose-600',
    valueText: 'text-rose-700',
    icon: ShieldAlert,
  },
  ALERTA: {
    label: 'ALERTA',
    border: 'border-amber-300 ring-1 ring-amber-100',
    badge: 'bg-amber-100 text-amber-800 border-amber-200',
    bar: 'bg-amber-500',
    valueText: 'text-amber-700',
    icon: AlertTriangle,
  },
  NORMAL: {
    label: 'NORMAL',
    border: 'border-slate-200 hover:border-sky-300',
    badge: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    bar: 'bg-emerald-500',
    valueText: 'text-slate-900',
    icon: CheckCircle2,
  },
  SEM_DADOS: {
    label: 'SEM DADOS',
    border: 'border-slate-200 hover:border-slate-300',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    bar: 'bg-slate-300',
    valueText: 'text-slate-400',
    icon: Activity,
  },
};

export function PontoTelemetriaCard({ card, onSelect }: PontoTelemetriaCardProps) {
  const style = STATUS_STYLE[card.statusOperacional];
  const StatusIcon = style.icon;
  const nivelPct = Math.min(100, Math.max(0, card.nivelCalculadoPct ?? 0));
  const isOnline = card.statusConexao === 'ONLINE';

  return (
    <button
      type="button"
      onClick={() => onSelect(card)}
      className={`group flex w-full flex-col rounded-2xl border bg-white p-5 text-left shadow-sm transition hover:shadow-md ${style.border}`}
    >
      {/* Topo: Identificação + Badge de Status do Gás */}
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-2">
            <span className="truncate text-base font-bold text-slate-900 group-hover:text-sky-700">
              {card.nomeIdentificacao}
            </span>
          </div>
          <p className="mt-0.5 truncate text-xs font-medium text-slate-500">
            {card.setorNome}
            {card.localizacaoEspecifica ? ` • ${card.localizacaoEspecifica}` : ''}
          </p>
        </div>

        <span
          className={`inline-flex shrink-0 items-center gap-1 rounded-full border px-2.5 py-1 text-[11px] font-bold tracking-wide ${style.badge}`}
        >
          {card.statusOperacional === 'CRITICO' && (
            <span className="h-2 w-2 animate-pulse rounded-full bg-rose-600" />
          )}
          <StatusIcon className="h-3.5 w-3.5" />
          {style.label}
        </span>
      </div>

      {/* Etiqueta do Gás + Capacidade */}
      <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
        <span className="rounded-md bg-sky-50 px-2 py-0.5 font-semibold text-sky-800">
          {TIPO_GAS_LABELS[card.tipoGas] ?? card.tipoGas}
        </span>
        <span className="rounded-md bg-slate-100 px-2 py-0.5 font-medium text-slate-600">
          {formatNumber(card.capacidadeNominalLitros, 0)} L
        </span>
      </div>

      {/* Leitura Principal: Pressão e Nível % */}
      <div className="mt-4 flex items-end justify-between">
        <div>
          <span className="text-[11px] font-medium uppercase tracking-wider text-slate-400">
            Pressão Atual
          </span>
          <div className="mt-0.5 flex items-baseline gap-1.5">
            <span className={`text-3xl font-extrabold tracking-tight ${style.valueText}`}>
              {card.pressaoAtualBar !== null ? formatNumber(card.pressaoAtualBar, 1) : '—'}
            </span>
            <span className="text-sm font-semibold text-slate-500">bar</span>
          </div>
        </div>

        <div className="text-right">
          <span className="text-[11px] font-medium uppercase tracking-wider text-slate-400">
            Nível
          </span>
          <p className="mt-0.5 text-xl font-bold text-slate-800">
            {card.nivelCalculadoPct !== null ? `${formatNumber(card.nivelCalculadoPct, 0)}%` : '—'}
          </p>
        </div>
      </div>

      {/* Barra de Progresso do Cilindro */}
      <div className="mt-3">
        <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            className={`h-full rounded-full transition-all duration-500 ${style.bar}`}
            style={{ width: `${card.nivelCalculadoPct !== null ? nivelPct : 0}%` }}
          />
        </div>
        <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-400">
          <span>Crítico ≤ {formatNumber(card.pressaoCriticaBar, 0)} bar</span>
          <span>Alerta ≤ {formatNumber(card.pressaoAlertaBar, 0)} bar</span>
          <span>Normal {formatNumber(card.pressaoTrabalhoNormalBar, 0)} bar</span>
        </div>
      </div>

      {/* Rodapé: Telemetria do Hardware (ESP32) */}
      <div className="mt-4 border-t border-slate-100 pt-3">
        {card.dispositivoId ? (
          <div className="space-y-2">
            <div className="flex items-center justify-between text-xs">
              <span className="inline-flex items-center gap-1.5 font-mono text-[11px] text-slate-500">
                <Cpu className="h-3.5 w-3.5 text-slate-400" />
                {card.macAddress}
              </span>

              <span
                className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                  isOnline
                    ? 'bg-emerald-50 text-emerald-700'
                    : 'bg-slate-100 text-slate-600'
                }`}
              >
                {isOnline ? <Wifi className="h-3 w-3" /> : <WifiOff className="h-3 w-3" />}
                {card.statusConexao ?? 'OFFLINE'}
              </span>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500">
              <div className="flex items-center gap-3">
                <span className="inline-flex items-center gap-1" title="Temperatura">
                  <Thermometer className="h-3.5 w-3.5 text-slate-400" />
                  {card.temperaturaCelsius !== null
                    ? `${formatNumber(card.temperaturaCelsius, 1)}°C`
                    : '—'}
                </span>
                <span className="inline-flex items-center gap-1" title="Bateria / Tensão">
                  <Battery className="h-3.5 w-3.5 text-slate-400" />
                  {card.bateriaOuTensaoVolts !== null
                    ? `${formatNumber(card.bateriaOuTensaoVolts, 2)}V`
                    : '—'}
                </span>
                <span className="inline-flex items-center gap-1" title="Sinal Wi-Fi (RSSI)">
                  <Signal className="h-3.5 w-3.5 text-slate-400" />
                  {card.rssiDbm !== null ? `${card.rssiDbm} dBm` : '—'}
                </span>
              </div>

              <span className="inline-flex items-center gap-1 text-slate-400">
                <Clock className="h-3 w-3" />
                {formatRelativeTime(card.ultimaLeituraEm ?? card.ultimaComunicacao)}
              </span>
            </div>
          </div>
        ) : (
          <div className="flex items-center justify-between text-xs text-slate-400">
            <span className="inline-flex items-center gap-1.5">
              <MapPin className="h-3.5 w-3.5" />
              Sem dispositivo IoT vinculado
            </span>
            <span className="font-medium text-sky-600 group-hover:underline">Ver detalhes →</span>
          </div>
        )}
      </div>
    </button>
  );
}
