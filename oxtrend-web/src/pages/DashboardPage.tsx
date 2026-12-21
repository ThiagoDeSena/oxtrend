import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Loader2,
  RefreshCw,
  Search,
  ShieldAlert,
  Wifi,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { telemetriaService } from '../services/telemetriaService';
import { setorService } from '../services/setorService';
import { getApiErrorMessage } from '../services/api';
import type { DashboardPontoCardResponse, StatusOperacional } from '../types/telemetria';
import type { SetorResponse } from '../types/setor';
import { PontoTelemetriaCard } from '../components/telemetria/PontoTelemetriaCard';
import { SerieTemporalModal } from '../components/telemetria/SerieTemporalModal';
import { AlertBanner } from '../components/ui/AlertBanner';

const SEVERITY_ORDER: Record<StatusOperacional, number> = {
  CRITICO: 0,
  ALERTA: 1,
  NORMAL: 2,
  SEM_DADOS: 3,
};

export function DashboardPage() {
  const { usuario, activeEmpresaId } = useAuth();
  const isSuperAdmin = usuario?.role === 'SUPER_ADMIN';
  const operadorTemSetorFixo = Boolean(usuario?.setorId);

  const [cards, setCards] = useState<DashboardPontoCardResponse[]>([]);
  const [setores, setSetores] = useState<SetorResponse[]>([]);
  const [setorFilter, setSetorFilter] = useState<{ empresaId: string | null; setorId: string }>({
    empresaId: activeEmpresaId,
    setorId: '',
  });
  const selectedSetorId = setorFilter.empresaId === activeEmpresaId ? setorFilter.setorId : '';

  const [selectedStatus, setSelectedStatus] = useState<StatusOperacional | 'TODOS'>('TODOS');
  const [searchTerm, setSearchTerm] = useState('');
  const [autoRefresh, setAutoRefresh] = useState(true);
  const [lastUpdated, setLastUpdated] = useState<Date | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [selectedCard, setSelectedCard] = useState<DashboardPontoCardResponse | null>(null);

  const carregarDashboard = useCallback(
    async (silent = false) => {
      if (isSuperAdmin && !activeEmpresaId) {
        setCards([]);
        setLoading(false);
        return;
      }

      if (silent) {
        setRefreshing(true);
      } else {
        setLoading(true);
      }
      setError(null);

      try {
        const data = await telemetriaService.listarDashboard({
          empresaId: isSuperAdmin ? activeEmpresaId : undefined,
          setorId: selectedSetorId || undefined,
        });
        setCards(data);
        setLastUpdated(new Date());
      } catch (err) {
        setError(getApiErrorMessage(err, 'Não foi possível carregar o dashboard de telemetria.'));
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [isSuperAdmin, activeEmpresaId, selectedSetorId]
  );

  // Carrega setores ativos do tenant selecionado
  useEffect(() => {
    let active = true;

    async function loadSetores() {
      if (isSuperAdmin && !activeEmpresaId) {
        if (active) setSetores([]);
        return;
      }
      try {
        const lista = await setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined);
        if (active) setSetores(lista);
      } catch {
        if (active) setSetores([]);
      }
    }

    void loadSetores();
    return () => {
      active = false;
    };
  }, [isSuperAdmin, activeEmpresaId]);

  // Carrega cards do dashboard quando o tenant ou setor selecionado muda
  useEffect(() => {
    let active = true;

    async function fetchCards() {
      if (isSuperAdmin && !activeEmpresaId) {
        if (active) {
          setCards([]);
          setLoading(false);
        }
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const data = await telemetriaService.listarDashboard({
          empresaId: isSuperAdmin ? activeEmpresaId : undefined,
          setorId: selectedSetorId || undefined,
        });
        if (active) {
          setCards(data);
          setLastUpdated(new Date());
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Não foi possível carregar o dashboard de telemetria.'));
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void fetchCards();
    return () => {
      active = false;
    };
  }, [isSuperAdmin, activeEmpresaId, selectedSetorId]);

  // Auto-refresh a cada 15 segundos
  useEffect(() => {
    if (!autoRefresh) return;
    const timer = window.setInterval(() => {
      void carregarDashboard(true);
    }, 15_000);
    return () => window.clearInterval(timer);
  }, [autoRefresh, carregarDashboard]);

  const kpis = useMemo(() => {
    const total = cards.length;
    const criticos = cards.filter((c) => c.statusOperacional === 'CRITICO').length;
    const alertas = cards.filter((c) => c.statusOperacional === 'ALERTA').length;
    const normais = cards.filter((c) => c.statusOperacional === 'NORMAL').length;
    const online = cards.filter((c) => c.statusConexao === 'ONLINE').length;
    const comHardware = cards.filter((c) => c.dispositivoId !== null).length;
    return { total, criticos, alertas, normais, online, comHardware };
  }, [cards]);

  const cardsFiltrados = useMemo(() => {
    const termo = searchTerm.trim().toLowerCase();
    return [...cards]
      .filter((c) => {
        if (selectedStatus !== 'TODOS' && c.statusOperacional !== selectedStatus) {
          return false;
        }
        if (termo) {
          const matchNome = c.nomeIdentificacao.toLowerCase().includes(termo);
          const matchSetor = c.setorNome.toLowerCase().includes(termo);
          const matchMac = (c.macAddress ?? '').toLowerCase().includes(termo);
          return matchNome || matchSetor || matchMac;
        }
        return true;
      })
      .sort((a, b) => {
        const diff = SEVERITY_ORDER[a.statusOperacional] - SEVERITY_ORDER[b.statusOperacional];
        if (diff !== 0) return diff;
        return a.nomeIdentificacao.localeCompare(b.nomeIdentificacao);
      });
  }, [cards, selectedStatus, searchTerm]);

  if (isSuperAdmin && !activeEmpresaId) {
    return (
      <AlertBanner variant="warning" className="p-6">
        Selecione ou cadastre uma empresa no seletor <strong>Tenant Ativo</strong> no topo da
        página para visualizar a telemetria.
      </AlertBanner>
    );
  }

  return (
    <div className="space-y-6">
      {/* Cabeçalho e Controles de Tempo Real */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Monitoramento em Tempo Real
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Clique em qualquer ponto monitorado para inspecionar o gráfico histórico de pressão e
            consumo.
          </p>
        </div>

        <div className="flex items-center gap-3">
          {lastUpdated && (
            <span className="hidden text-xs text-slate-400 sm:inline">
              Atualizado às {lastUpdated.toLocaleTimeString('pt-BR')}
            </span>
          )}

          <button
            type="button"
            onClick={() => setAutoRefresh((prev) => !prev)}
            className={`inline-flex items-center gap-2 rounded-lg border px-3 py-2 text-xs font-semibold transition ${
              autoRefresh
                ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                : 'border-slate-200 bg-white text-slate-600'
            }`}
          >
            <span
              className={`h-2 w-2 rounded-full ${
                autoRefresh ? 'animate-pulse bg-emerald-500' : 'bg-slate-400'
              }`}
            />
            Tempo Real (15s)
          </button>

          <button
            type="button"
            onClick={() => void carregarDashboard(true)}
            disabled={refreshing}
            className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-3.5 py-2 text-xs font-semibold text-white shadow-xs transition hover:bg-sky-700 disabled:opacity-60"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${refreshing ? 'animate-spin' : ''}`} />
            Atualizar
          </button>
        </div>
      </div>

      {/* KPIs Executivos */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-5">
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-xs">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-medium">Pontos Ativos</span>
            <Activity className="h-4 w-4 text-sky-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">{kpis.total}</p>
        </div>

        <div className="rounded-xl border border-rose-200 bg-rose-50/40 p-4 shadow-xs">
          <div className="flex items-center justify-between text-rose-700">
            <span className="text-xs font-semibold">Críticos</span>
            <ShieldAlert className="h-4 w-4 text-rose-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-rose-700">{kpis.criticos}</p>
        </div>

        <div className="rounded-xl border border-amber-200 bg-amber-50/40 p-4 shadow-xs">
          <div className="flex items-center justify-between text-amber-700">
            <span className="text-xs font-semibold">Em Alerta</span>
            <AlertTriangle className="h-4 w-4 text-amber-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-amber-700">{kpis.alertas}</p>
        </div>

        <div className="rounded-xl border border-emerald-200 bg-emerald-50/40 p-4 shadow-xs">
          <div className="flex items-center justify-between text-emerald-700">
            <span className="text-xs font-semibold">Operação Normal</span>
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-emerald-700">{kpis.normais}</p>
        </div>

        <div className="col-span-2 rounded-xl border border-slate-200 bg-white p-4 shadow-xs lg:col-span-1">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-medium">Sensores Online</span>
            <Wifi className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {kpis.online}
            <span className="text-sm font-medium text-slate-400"> / {kpis.comHardware}</span>
          </p>
        </div>
      </div>

      {/* Barra de Filtros */}
      <div className="flex flex-wrap items-center gap-3 rounded-xl border border-slate-200 bg-white p-3.5 shadow-xs">
        <div className="relative min-w-56 flex-1">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="Buscar por ponto, setor ou MAC Address..."
            className="w-full rounded-lg border border-slate-200 py-2 pl-9 pr-3 text-sm text-slate-800 placeholder:text-slate-400 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
          />
        </div>

        {!operadorTemSetorFixo && (
          <select
            value={selectedSetorId}
            onChange={(e) =>
              setSetorFilter({ empresaId: activeEmpresaId, setorId: e.target.value })
            }
            className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-700 focus:border-sky-500 focus:outline-none"
          >
            <option value="">Todos os setores</option>
            {setores.map((s) => (
              <option key={s.id} value={s.id}>
                {s.nome}
              </option>
            ))}
          </select>
        )}

        <select
          value={selectedStatus}
          onChange={(e) => setSelectedStatus(e.target.value as StatusOperacional | 'TODOS')}
          className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-700 focus:border-sky-500 focus:outline-none"
        >
          <option value="TODOS">Todos os status</option>
          <option value="CRITICO">Crítico</option>
          <option value="ALERTA">Alerta</option>
          <option value="NORMAL">Normal</option>
          <option value="SEM_DADOS">Sem Dados</option>
        </select>
      </div>

      {/* Conteúdo Principal */}
      {error && <AlertBanner variant="error">{error}</AlertBanner>}

      {loading ? (
        <div className="flex h-64 flex-col items-center justify-center gap-2 text-slate-500">
          <Loader2 className="h-8 w-8 animate-spin text-sky-600" />
          <span className="text-sm">Carregando pontos monitorados...</span>
        </div>
      ) : cardsFiltrados.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <p className="text-base font-semibold text-slate-700">
            Nenhum ponto de monitoramento encontrado.
          </p>
          <p className="mt-1 text-sm text-slate-500">
            Ajuste os filtros acima ou cadastre novos pontos na aba Pontos & Cilindros.
          </p>
        </div>
      ) : (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {cardsFiltrados.map((card) => (
            <PontoTelemetriaCard
              key={card.pontoMonitoramentoId}
              card={card}
              onSelect={setSelectedCard}
            />
          ))}
        </div>
      )}

      {/* Modal de Série Temporal */}
      {selectedCard && (
        <SerieTemporalModal ponto={selectedCard} onClose={() => setSelectedCard(null)} />
      )}
    </div>
  );
}
