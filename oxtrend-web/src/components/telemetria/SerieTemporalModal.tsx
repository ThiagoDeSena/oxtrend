import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { Loader2, RefreshCw, TrendingDown, X } from 'lucide-react';
import { telemetriaService } from '../../services/telemetriaService';
import { getApiErrorMessage } from '../../services/api';
import type { DashboardPontoCardResponse, SerieTemporalResponse } from '../../types/telemetria';
import { formatDateTime, formatNumber, formatShortTime, TIPO_GAS_LABELS } from '../../utils/formatters';
import { AlertBanner } from '../ui/AlertBanner';

interface SerieTemporalModalProps {
  ponto: DashboardPontoCardResponse;
  onClose: () => void;
}

type JanelaHoras = 1 | 6 | 24 | 72 | 168;
type MetricaGrafico = 'pressaoAtualBar' | 'nivelCalculadoPct';

const JANELAS: { label: string; horas: JanelaHoras }[] = [
  { label: '1h', horas: 1 },
  { label: '6h', horas: 6 },
  { label: '24h', horas: 24 },
  { label: '3 dias', horas: 72 },
  { label: '7 dias', horas: 168 },
];

interface ChartPoint {
  label: string;
  timestampIso: string;
  pressaoAtualBar: number;
  nivelCalculadoPct: number;
  temperaturaCelsius: number | null;
  bateriaOuTensaoVolts: number | null;
}

interface CustomTooltipProps {
  active?: boolean;
  payload?: Array<{ payload: ChartPoint }>;
}

function TelemetryTooltip({ active, payload }: CustomTooltipProps) {
  if (!active || !payload || payload.length === 0) return null;
  const item = payload[0].payload;

  return (
    <div className="rounded-xl border border-slate-200 bg-white/95 p-3 text-xs shadow-lg backdrop-blur">
      <p className="font-semibold text-slate-900">{formatDateTime(item.timestampIso)}</p>
      <div className="mt-2 space-y-1">
        <p className="flex justify-between gap-4 text-slate-600">
          <span>Pressão:</span>
          <span className="font-bold text-sky-700">{formatNumber(item.pressaoAtualBar, 2)} bar</span>
        </p>
        <p className="flex justify-between gap-4 text-slate-600">
          <span>Nível:</span>
          <span className="font-bold text-slate-900">{formatNumber(item.nivelCalculadoPct, 1)}%</span>
        </p>
        {item.temperaturaCelsius !== null && (
          <p className="flex justify-between gap-4 text-slate-500">
            <span>Temperatura:</span>
            <span>{formatNumber(item.temperaturaCelsius, 1)} °C</span>
          </p>
        )}
        {item.bateriaOuTensaoVolts !== null && (
          <p className="flex justify-between gap-4 text-slate-500">
            <span>Tensão:</span>
            <span>{formatNumber(item.bateriaOuTensaoVolts, 2)} V</span>
          </p>
        )}
      </div>
    </div>
  );
}

export function SerieTemporalModal({ ponto, onClose }: SerieTemporalModalProps) {
  const [janelaHoras, setJanelaHoras] = useState<JanelaHoras>(24);
  const [metrica, setMetrica] = useState<MetricaGrafico>('pressaoAtualBar');
  const [serie, setSerie] = useState<SerieTemporalResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const carregarSerie = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const fim = new Date();
      const inicio = new Date(fim.getTime() - janelaHoras * 60 * 60 * 1000);
      const data = await telemetriaService.buscarSerieTemporal(ponto.pontoMonitoramentoId, {
        inicio: inicio.toISOString(),
        fim: fim.toISOString(),
      });
      setSerie(data);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar a série temporal.'));
    } finally {
      setLoading(false);
    }
  }, [ponto.pontoMonitoramentoId, janelaHoras]);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      setLoading(true);
      setError(null);
      try {
        const fim = new Date();
        const inicio = new Date(fim.getTime() - janelaHoras * 60 * 60 * 1000);
        const data = await telemetriaService.buscarSerieTemporal(ponto.pontoMonitoramentoId, {
          inicio: inicio.toISOString(),
          fim: fim.toISOString(),
        });
        if (active) setSerie(data);
      } catch (err) {
        if (active) setError(getApiErrorMessage(err, 'Erro ao carregar a série temporal.'));
      } finally {
        if (active) setLoading(false);
      }
    }

    void fetchInitial();
    return () => {
      active = false;
    };
  }, [ponto.pontoMonitoramentoId, janelaHoras]);

  useEffect(() => {
    function handleKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape') onClose();
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [onClose]);

  const chartData = useMemo<ChartPoint[]>(() => {
    if (!serie) return [];
    const includeDate = janelaHoras > 24;
    return serie.leituras.map((l) => ({
      label: formatShortTime(l.timestampLeitura, includeDate),
      timestampIso: l.timestampLeitura,
      pressaoAtualBar: l.pressaoAtualBar,
      nivelCalculadoPct: l.nivelCalculadoPct,
      temperaturaCelsius: l.temperaturaCelsius,
      bateriaOuTensaoVolts: l.bateriaOuTensaoVolts,
    }));
  }, [serie, janelaHoras]);

  const stats = useMemo(() => {
    if (!serie || serie.leituras.length === 0) return null;
    const pressoes = serie.leituras.map((l) => l.pressaoAtualBar);
    const min = Math.min(...pressoes);
    const max = Math.max(...pressoes);
    const media = pressoes.reduce((acc, v) => acc + v, 0) / pressoes.length;
    const ultima = pressoes[pressoes.length - 1];
    return { min, max, media, ultima };
  }, [serie]);

  const yDomainMax = useMemo(() => {
    if (metrica === 'nivelCalculadoPct') return 105;
    const refNormal = serie?.pressaoTrabalhoNormalBar ?? ponto.pressaoTrabalhoNormalBar;
    const maxLeitura = stats?.max ?? 0;
    return Math.ceil(Math.max(refNormal, maxLeitura) * 1.1);
  }, [metrica, serie, ponto.pressaoTrabalhoNormalBar, stats]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-xs"
      onClick={onClose}
    >
      <div
        className="flex max-h-[92vh] w-full max-w-4xl flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header do Modal */}
        <div className="flex items-start justify-between gap-4 border-b border-slate-200 px-6 py-4">
          <div>
            <div className="flex items-center gap-2">
              <TrendingDown className="h-5 w-5 text-sky-600" />
              <h2 className="text-lg font-bold text-slate-900">{ponto.nomeIdentificacao}</h2>
            </div>
            <p className="mt-0.5 text-xs text-slate-500">
              {ponto.setorNome} • {TIPO_GAS_LABELS[ponto.tipoGas]} •{' '}
              {formatNumber(ponto.capacidadeNominalLitros, 0)} L
              {ponto.macAddress ? ` • MAC ${ponto.macAddress}` : ''}
            </p>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => void carregarSerie()}
              disabled={loading}
              title="Atualizar gráfico"
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-100 disabled:opacity-50"
            >
              <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
            </button>
            <button
              type="button"
              onClick={onClose}
              aria-label="Fechar"
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 transition hover:bg-slate-100"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Corpo com scroll */}
        <div className="flex-1 overflow-y-auto p-6">
          {/* Controles: Janela de Tempo + Métrica */}
          <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
            <div className="inline-flex rounded-lg border border-slate-200 bg-slate-50 p-1">
              {JANELAS.map((j) => (
                <button
                  key={j.horas}
                  type="button"
                  onClick={() => setJanelaHoras(j.horas)}
                  className={`rounded-md px-3 py-1.5 text-xs font-semibold transition ${
                    janelaHoras === j.horas
                      ? 'bg-sky-600 text-white shadow-xs'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {j.label}
                </button>
              ))}
            </div>

            <div className="inline-flex rounded-lg border border-slate-200 bg-slate-50 p-1">
              <button
                type="button"
                onClick={() => setMetrica('pressaoAtualBar')}
                className={`rounded-md px-3 py-1.5 text-xs font-semibold transition ${
                  metrica === 'pressaoAtualBar'
                    ? 'bg-white text-slate-900 shadow-xs'
                    : 'text-slate-500 hover:text-slate-900'
                }`}
              >
                Pressão (bar)
              </button>
              <button
                type="button"
                onClick={() => setMetrica('nivelCalculadoPct')}
                className={`rounded-md px-3 py-1.5 text-xs font-semibold transition ${
                  metrica === 'nivelCalculadoPct'
                    ? 'bg-white text-slate-900 shadow-xs'
                    : 'text-slate-500 hover:text-slate-900'
                }`}
              >
                Nível (%)
              </button>
            </div>
          </div>

          {/* Estatísticas da Janela */}
          {stats && (
            <div className="mb-5 grid grid-cols-2 gap-3 sm:grid-cols-4">
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                <p className="text-[11px] font-medium text-slate-500">Última Leitura</p>
                <p className="mt-0.5 text-lg font-bold text-slate-900">
                  {formatNumber(stats.ultima, 1)} bar
                </p>
              </div>
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                <p className="text-[11px] font-medium text-slate-500">Mínima na Janela</p>
                <p className="mt-0.5 text-lg font-bold text-rose-700">
                  {formatNumber(stats.min, 1)} bar
                </p>
              </div>
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                <p className="text-[11px] font-medium text-slate-500">Máxima na Janela</p>
                <p className="mt-0.5 text-lg font-bold text-emerald-700">
                  {formatNumber(stats.max, 1)} bar
                </p>
              </div>
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                <p className="text-[11px] font-medium text-slate-500">Total de Leituras</p>
                <p className="mt-0.5 text-lg font-bold text-sky-700">{serie?.totalLeituras ?? 0}</p>
              </div>
            </div>
          )}

          {/* Área do Gráfico */}
          {error ? (
            <AlertBanner variant="error">{error}</AlertBanner>
          ) : loading ? (
            <div className="flex h-80 flex-col items-center justify-center gap-2 text-slate-500">
              <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
              <span className="text-sm">Carregando histórico de telemetria...</span>
            </div>
          ) : chartData.length === 0 ? (
            <div className="flex h-80 flex-col items-center justify-center rounded-xl border border-dashed border-slate-300 bg-slate-50 text-center">
              <p className="text-sm font-semibold text-slate-700">
                Nenhuma leitura encontrada nesta janela de tempo.
              </p>
              <p className="mt-1 text-xs text-slate-500">
                Amplie o período (ex.: 3 dias ou 7 dias) ou envie um pacote via AWS Lambda / Swagger.
              </p>
            </div>
          ) : (
            <div className="rounded-xl border border-slate-200 bg-white p-4">
              <div className="h-80 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={chartData} margin={{ top: 12, right: 20, left: 0, bottom: 0 }}>
                    <defs>
                      <linearGradient id="oxtrendArea" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#0284c7" stopOpacity={0.35} />
                        <stop offset="95%" stopColor="#0284c7" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis
                      dataKey="label"
                      tick={{ fontSize: 11, fill: '#64748b' }}
                      tickLine={false}
                      axisLine={{ stroke: '#cbd5e1' }}
                    />
                    <YAxis
                      domain={[0, yDomainMax]}
                      tick={{ fontSize: 11, fill: '#64748b' }}
                      tickLine={false}
                      axisLine={{ stroke: '#cbd5e1' }}
                      unit={metrica === 'pressaoAtualBar' ? ' bar' : '%'}
                    />
                    <Tooltip content={<TelemetryTooltip />} />

                    {metrica === 'pressaoAtualBar' && (
                      <>
                        <ReferenceLine
                          y={serie?.pressaoAlertaBar ?? ponto.pressaoAlertaBar}
                          stroke="#f59e0b"
                          strokeDasharray="5 5"
                          strokeWidth={1.5}
                          label={{
                            value: `Alerta (${formatNumber(ponto.pressaoAlertaBar, 0)} bar)`,
                            position: 'insideTopRight',
                            fill: '#b45309',
                            fontSize: 11,
                          }}
                        />
                        <ReferenceLine
                          y={serie?.pressaoCriticaBar ?? ponto.pressaoCriticaBar}
                          stroke="#e11d48"
                          strokeDasharray="5 5"
                          strokeWidth={1.5}
                          label={{
                            value: `Crítico (${formatNumber(ponto.pressaoCriticaBar, 0)} bar)`,
                            position: 'insideTopRight',
                            fill: '#be123c',
                            fontSize: 11,
                          }}
                        />
                      </>
                    )}

                    <Area
                      type="monotone"
                      dataKey={metrica}
                      stroke="#0284c7"
                      strokeWidth={2.5}
                      fill="url(#oxtrendArea)"
                      dot={chartData.length <= 40 ? { r: 3, fill: '#0284c7' } : false}
                      activeDot={{ r: 5, fill: '#0369a1' }}
                    />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
