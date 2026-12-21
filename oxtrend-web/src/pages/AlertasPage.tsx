import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCheck,
  CheckCircle2,
  Clock,
  Info,
  Loader2,
  RefreshCw,
  ShieldAlert,
  Sparkles,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { alertaService } from '../services/alertaService';
import { getApiErrorMessage } from '../services/api';
import type { NivelSeveridade, NotificacaoResponse, StatusIncidente } from '../types/alerta';
import { formatDateTime, formatNumber } from '../utils/formatters';
import { AlertBanner } from '../components/ui/AlertBanner';

type AbaFiltro = 'ATIVOS' | StatusIncidente | 'TODOS';

const SEVERITY_BADGE: Record<NivelSeveridade, string> = {
  CRITICO: 'bg-rose-100 text-rose-800 border-rose-200',
  ALERTA: 'bg-amber-100 text-amber-800 border-amber-200',
  INFO: 'bg-sky-100 text-sky-800 border-sky-200',
};

const STATUS_BADGE: Record<StatusIncidente, string> = {
  ABERTO: 'bg-rose-50 text-rose-700 border-rose-200',
  RECONHECIDO: 'bg-amber-50 text-amber-700 border-amber-200',
  RESOLVIDO: 'bg-emerald-50 text-emerald-700 border-emerald-200',
};

export function AlertasPage() {
  const { usuario, activeEmpresaId } = useAuth();
  const isSuperAdmin = usuario?.role === 'SUPER_ADMIN';

  const [incidentes, setIncidentes] = useState<NotificacaoResponse[]>([]);
  const [aba, setAba] = useState<AbaFiltro>('ATIVOS');
  const [severidadeFiltro, setSeveridadeFiltro] = useState<NivelSeveridade | 'TODAS'>('TODAS');
  const [loading, setLoading] = useState(true);
  const [actionId, setActionId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const carregarIncidentes = useCallback(async () => {
    if (isSuperAdmin && !activeEmpresaId) {
      setIncidentes([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const lista = await alertaService.listarIncidentes({
        empresaId: isSuperAdmin ? activeEmpresaId : undefined,
      });
      setIncidentes(lista);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar o painel de incidentes.'));
    } finally {
      setLoading(false);
    }
  }, [isSuperAdmin, activeEmpresaId]);

  useEffect(() => {
    let active = true;

    async function fetchIncidentes() {
      if (isSuperAdmin && !activeEmpresaId) {
        if (active) {
          setIncidentes([]);
          setLoading(false);
        }
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const lista = await alertaService.listarIncidentes({
          empresaId: isSuperAdmin ? activeEmpresaId : undefined,
        });
        if (active) setIncidentes(lista);
      } catch (err) {
        if (active) setError(getApiErrorMessage(err, 'Erro ao carregar o painel de incidentes.'));
      } finally {
        if (active) setLoading(false);
      }
    }

    void fetchIncidentes();
    return () => {
      active = false;
    };
  }, [isSuperAdmin, activeEmpresaId]);

  const handleReconhecer = async (id: string) => {
    setActionId(id);
    setError(null);
    try {
      const atualizado = await alertaService.reconhecer(id);
      setIncidentes((prev) => prev.map((item) => (item.id === id ? atualizado : item)));
    } catch (err) {
      setError(getApiErrorMessage(err, 'Não foi possível reconhecer o incidente.'));
    } finally {
      setActionId(null);
    }
  };

  const handleResolver = async (id: string) => {
    setActionId(id);
    setError(null);
    try {
      const atualizado = await alertaService.resolver(id);
      setIncidentes((prev) => prev.map((item) => (item.id === id ? atualizado : item)));
    } catch (err) {
      setError(getApiErrorMessage(err, 'Não foi possível resolver o incidente.'));
    } finally {
      setActionId(null);
    }
  };

  const resumo = useMemo(() => {
    const abertos = incidentes.filter((i) => i.statusIncidente === 'ABERTO').length;
    const reconhecidos = incidentes.filter((i) => i.statusIncidente === 'RECONHECIDO').length;
    const resolvidos = incidentes.filter((i) => i.statusIncidente === 'RESOLVIDO').length;
    const criticosAtivos = incidentes.filter(
      (i) => i.statusIncidente !== 'RESOLVIDO' && i.nivelSeveridade === 'CRITICO'
    ).length;
    return { abertos, reconhecidos, resolvidos, ativos: abertos + reconhecidos, criticosAtivos };
  }, [incidentes]);

  const filtrados = useMemo(() => {
    return incidentes.filter((item) => {
      if (aba === 'ATIVOS' && item.statusIncidente === 'RESOLVIDO') return false;
      if (aba !== 'ATIVOS' && aba !== 'TODOS' && item.statusIncidente !== aba) return false;
      if (severidadeFiltro !== 'TODAS' && item.nivelSeveridade !== severidadeFiltro) return false;
      return true;
    });
  }, [incidentes, aba, severidadeFiltro]);

  if (isSuperAdmin && !activeEmpresaId) {
    return (
      <AlertBanner variant="warning" className="p-6">
        Selecione uma empresa no seletor <strong>Tenant Ativo</strong> no topo da página para
        consultar os incidentes.
      </AlertBanner>
    );
  }

  return (
    <div className="space-y-6">
      {/* Cabeçalho */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Painel de Alertas e Incidentes
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Acompanhe alertas automáticos de pressão crítica, predições da IA e registre ciência ou
            resolução.
          </p>
        </div>

        <button
          type="button"
          onClick={() => void carregarIncidentes()}
          disabled={loading}
          className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 shadow-xs transition hover:bg-slate-50 disabled:opacity-60"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
          Atualizar Lista
        </button>
      </div>

      {/* Cards de Resumo */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <div className="rounded-xl border border-rose-200 bg-rose-50/50 p-4">
          <span className="text-xs font-semibold text-rose-700">Críticos Ativos</span>
          <p className="mt-1 text-2xl font-bold text-rose-700">{resumo.criticosAtivos}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <span className="text-xs font-medium text-slate-500">Abertos</span>
          <p className="mt-1 text-2xl font-bold text-slate-900">{resumo.abertos}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <span className="text-xs font-medium text-slate-500">Reconhecidos</span>
          <p className="mt-1 text-2xl font-bold text-amber-700">{resumo.reconhecidos}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4">
          <span className="text-xs font-medium text-slate-500">Resolvidos</span>
          <p className="mt-1 text-2xl font-bold text-emerald-700">{resumo.resolvidos}</p>
        </div>
      </div>

      {/* Filtros por Status e Severidade */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-3">
        <div className="flex flex-wrap gap-1.5">
          {(
            [
              { key: 'ATIVOS', label: `Ativos (${resumo.ativos})` },
              { key: 'ABERTO', label: `Abertos (${resumo.abertos})` },
              { key: 'RECONHECIDO', label: `Reconhecidos (${resumo.reconhecidos})` },
              { key: 'RESOLVIDO', label: `Resolvidos (${resumo.resolvidos})` },
              { key: 'TODOS', label: `Todos (${incidentes.length})` },
            ] as { key: AbaFiltro; label: string }[]
          ).map((tab) => (
            <button
              key={tab.key}
              type="button"
              onClick={() => setAba(tab.key)}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                aba === tab.key
                  ? 'bg-sky-600 text-white'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <select
          value={severidadeFiltro}
          onChange={(e) => setSeveridadeFiltro(e.target.value as NivelSeveridade | 'TODAS')}
          className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-slate-700 focus:border-sky-500 focus:outline-none"
        >
          <option value="TODAS">Todas as severidades</option>
          <option value="CRITICO">Crítico</option>
          <option value="ALERTA">Alerta</option>
          <option value="INFO">Informativo / IA</option>
        </select>
      </div>

      {error && <AlertBanner variant="error">{error}</AlertBanner>}

      {/* Lista de Incidentes */}
      {loading ? (
        <div className="flex h-56 flex-col items-center justify-center gap-2 text-slate-500">
          <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
          <span className="text-sm">Carregando incidentes...</span>
        </div>
      ) : filtrados.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-500" />
          <p className="mt-3 text-base font-semibold text-slate-800">
            Nenhum incidente nesta visualização.
          </p>
          <p className="mt-1 text-sm text-slate-500">
            Quando um cilindro atingir níveis de alerta ou a IA detectar anomalias, o incidente
            aparecerá aqui.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {filtrados.map((item) => {
            const isIA = /^(IA:|\[IA\]|PREDI[ÇC][ÃA]O|MICROVAZAMENTO|AUTONOMIA)/i.test(item.titulo);
            const busy = actionId === item.id;

            return (
              <div
                key={item.id}
                className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs lg:flex-row lg:items-center"
              >
                <div className="min-w-0 flex-1 space-y-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-bold ${SEVERITY_BADGE[item.nivelSeveridade]}`}
                    >
                      {item.nivelSeveridade === 'CRITICO' ? (
                        <ShieldAlert className="h-3.5 w-3.5" />
                      ) : item.nivelSeveridade === 'ALERTA' ? (
                        <AlertTriangle className="h-3.5 w-3.5" />
                      ) : (
                        <Info className="h-3.5 w-3.5" />
                      )}
                      {item.nivelSeveridade}
                    </span>

                    <span
                      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${STATUS_BADGE[item.statusIncidente]}`}
                    >
                      {item.statusIncidente}
                    </span>

                    {isIA && (
                      <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
                        <Sparkles className="h-3 w-3" />
                        Predição IA
                      </span>
                    )}

                    <span className="text-xs font-medium text-slate-500">
                      {item.pontoMonitoramentoNome} • {item.setorNome}
                    </span>
                  </div>

                  <div>
                    <h3 className="text-base font-bold text-slate-900">{item.titulo}</h3>
                    <p className="mt-0.5 text-sm text-slate-600">{item.mensagem}</p>
                  </div>

                  <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-400">
                    <span className="inline-flex items-center gap-1">
                      <Clock className="h-3.5 w-3.5" />
                      Aberto em {formatDateTime(item.createdAt)}
                    </span>

                    {item.pressaoNoMomentoBar !== null && (
                      <span className="font-medium text-slate-600">
                        Pressão no momento: {formatNumber(item.pressaoNoMomentoBar, 2)} bar
                      </span>
                    )}

                    {item.reconhecidoPorNome && (
                      <span className="text-amber-700">
                        Reconhecido por {item.reconhecidoPorNome} (
                        {formatDateTime(item.reconhecidoEm)})
                      </span>
                    )}

                    {item.resolvidoPorNome && (
                      <span className="text-emerald-700">
                        Resolvido por {item.resolvidoPorNome} ({formatDateTime(item.resolvidoEm)})
                      </span>
                    )}
                  </div>
                </div>

                {/* Botões de Ação */}
                {item.statusIncidente !== 'RESOLVIDO' && (
                  <div className="flex shrink-0 items-center gap-2">
                    {item.statusIncidente === 'ABERTO' && (
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => void handleReconhecer(item.id)}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-amber-300 bg-amber-50 px-3.5 py-2 text-xs font-semibold text-amber-800 transition hover:bg-amber-100 disabled:opacity-50"
                      >
                        {busy ? (
                          <Loader2 className="h-3.5 w-3.5 animate-spin" />
                        ) : (
                          <CheckCheck className="h-3.5 w-3.5" />
                        )}
                        Reconhecer
                      </button>
                    )}

                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => void handleResolver(item.id)}
                      className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-emerald-700 disabled:opacity-50"
                    >
                      {busy ? (
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <CheckCircle2 className="h-3.5 w-3.5" />
                      )}
                      Resolver
                    </button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
