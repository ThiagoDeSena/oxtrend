import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import {
  Gauge,
  History,
  Loader2,
  Pencil,
  Plus,
  Repeat,
  Trash2,
  X,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { pontoService } from '../services/pontoService';
import { setorService } from '../services/setorService';
import { getApiErrorMessage } from '../services/api';
import type { PontoMonitoramentoResponse } from '../types/ativos';
import type { SetorResponse } from '../types/setor';
import type { TipoGas } from '../types/telemetria';
import { formatNumber, TIPO_GAS_LABELS } from '../utils/formatters';
import { TrocaCilindroModal } from '../components/ativos/TrocaCilindroModal';
import { AlertBanner } from '../components/ui/AlertBanner';

const GAS_OPTIONS = Object.entries(TIPO_GAS_LABELS) as [TipoGas, string][];

export function PontosPage() {
  const { usuario, activeEmpresaId } = useAuth();
  const isSuperAdmin = usuario?.role === 'SUPER_ADMIN';
  const canManage = usuario?.role === 'SUPER_ADMIN' || usuario?.role === 'ADMIN_EMPRESA';

  const [pontos, setPontos] = useState<PontoMonitoramentoResponse[]>([]);
  const [setores, setSetores] = useState<SetorResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Modal CRUD
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<PontoMonitoramentoResponse | null>(null);
  const [setorId, setSetorId] = useState('');
  const [nomeIdentificacao, setNomeIdentificacao] = useState('');
  const [localizacaoEspecifica, setLocalizacaoEspecifica] = useState('');
  const [tipoGas, setTipoGas] = useState<TipoGas>('OXIGENIO_MEDICINAL');
  const [capacidade, setCapacidade] = useState('50');
  const [pressaoNormal, setPressaoNormal] = useState('150');
  const [pressaoAlerta, setPressaoAlerta] = useState('45');
  const [pressaoCritica, setPressaoCritica] = useState('20');
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Modal de Troca/Histórico
  const [trocaTarget, setTrocaTarget] = useState<{
    ponto: PontoMonitoramentoResponse;
    tab: 'registrar' | 'historico';
  } | null>(null);

  const carregarDados = useCallback(async () => {
    if (isSuperAdmin && !activeEmpresaId) {
      setPontos([]);
      setSetores([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const [listaPontos, listaSetores] = await Promise.all([
        pontoService.listarAtivos({ empresaId: isSuperAdmin ? activeEmpresaId : undefined }),
        setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
      ]);
      setPontos(listaPontos);
      setSetores(listaSetores);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar pontos de monitoramento.'));
    } finally {
      setLoading(false);
    }
  }, [isSuperAdmin, activeEmpresaId]);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      if (isSuperAdmin && !activeEmpresaId) {
        setPontos([]);
        setSetores([]);
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const [listaPontos, listaSetores] = await Promise.all([
          pontoService.listarAtivos({ empresaId: isSuperAdmin ? activeEmpresaId : undefined }),
          setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
        ]);
        if (active) {
          setPontos(listaPontos);
          setSetores(listaSetores);
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Erro ao carregar pontos de monitoramento.'));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    void fetchInitial();
    return () => {
      active = false;
    };
  }, [isSuperAdmin, activeEmpresaId]);

  useEffect(() => {
    if (!modalOpen) return;

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape' && !submitting) {
        setModalOpen(false);
      }
    }

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [modalOpen, submitting]);

  const abrirCriar = () => {
    setEditing(null);
    setSetorId(setores[0]?.id ?? '');
    setNomeIdentificacao('');
    setLocalizacaoEspecifica('');
    setTipoGas('OXIGENIO_MEDICINAL');
    setCapacidade('50');
    setPressaoNormal('150');
    setPressaoAlerta('45');
    setPressaoCritica('20');
    setFormError(null);
    setModalOpen(true);
  };

  const abrirEditar = (ponto: PontoMonitoramentoResponse) => {
    setEditing(ponto);
    setSetorId(ponto.setorId);
    setNomeIdentificacao(ponto.nomeIdentificacao);
    setLocalizacaoEspecifica(ponto.localizacaoEspecifica ?? '');
    setTipoGas(ponto.tipoGas);
    setCapacidade(String(ponto.capacidadeNominalLitros));
    setPressaoNormal(String(ponto.pressaoTrabalhoNormalBar));
    setPressaoAlerta(String(ponto.pressaoAlertaBar));
    setPressaoCritica(String(ponto.pressaoCriticaBar));
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);

    if (!nomeIdentificacao.trim()) {
      setFormError('Nome de identificação é obrigatório.');
      return;
    }

    const cap = Number(capacidade);
    const pNorm = Number(pressaoNormal);
    const pAlert = Number(pressaoAlerta);
    const pCrit = Number(pressaoCritica);

    if (!Number.isFinite(cap) || cap <= 0) {
      setFormError('Capacidade nominal deve ser maior que zero.');
      return;
    }

    if (
      !Number.isFinite(pNorm) ||
      !Number.isFinite(pAlert) ||
      !Number.isFinite(pCrit) ||
      pCrit <= 0 ||
      pAlert <= pCrit ||
      pNorm <= pAlert
    ) {
      setFormError('Os limiares devem seguir: Normal > Alerta > Crítica > 0.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        empresaId: isSuperAdmin ? activeEmpresaId : undefined,
        setorId,
        nomeIdentificacao: nomeIdentificacao.trim(),
        localizacaoEspecifica: localizacaoEspecifica.trim() || null,
        tipoGas,
        capacidadeNominalLitros: cap,
        pressaoTrabalhoNormalBar: pNorm,
        pressaoAlertaBar: pAlert,
        pressaoCriticaBar: pCrit,
      };

      if (editing) {
        await pontoService.atualizar(editing.id, payload);
      } else {
        await pontoService.criar(payload);
      }

      setModalOpen(false);
      await carregarDados();
    } catch (err) {
      setFormError(getApiErrorMessage(err, 'Não foi possível salvar o ponto de monitoramento.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDesativar = async (ponto: PontoMonitoramentoResponse) => {
    if (!window.confirm(`Desativar o ponto "${ponto.nomeIdentificacao}"?`)) return;
    setError(null);
    try {
      await pontoService.desativar(ponto.id);
      await carregarDados();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao desativar ponto.'));
    }
  };

  if (isSuperAdmin && !activeEmpresaId) {
    return (
      <AlertBanner variant="warning" className="p-5">
        Selecione uma empresa no seletor <strong>Tenant Ativo</strong> para gerenciar os pontos de
        monitoramento.
      </AlertBanner>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Pontos de Monitoramento & Cilindros
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Gerencie locais monitorados, limiares de segurança e registre a substituição física de
            cilindros.
          </p>
        </div>

        {canManage && (
          <button
            type="button"
            onClick={abrirCriar}
            disabled={setores.length === 0}
            title={setores.length === 0 ? 'Cadastre ao menos um setor antes' : ''}
            className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-4 py-2 text-xs font-semibold text-white shadow-xs transition hover:bg-sky-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            <Plus className="h-4 w-4" />
            Novo Ponto
          </button>
        )}
      </div>

      {canManage && !loading && setores.length === 0 && (
        <AlertBanner variant="warning" className="text-xs">
          Nenhum setor ativo encontrado para esta empresa. Cadastre primeiro um setor na aba{' '}
          <strong>Setores</strong> para criar pontos de monitoramento.
        </AlertBanner>
      )}

      {error && <AlertBanner variant="error">{error}</AlertBanner>}

      {loading ? (
        <div className="flex h-56 items-center justify-center text-slate-500">
          <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
        </div>
      ) : pontos.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Gauge className="mx-auto h-10 w-10 text-slate-400" />
          <p className="mt-3 text-base font-semibold text-slate-800">
            Nenhum ponto de monitoramento cadastrado.
          </p>
          <p className="mt-1 text-sm text-slate-500">
            {canManage ? (
              <>
                Clique em <strong>Novo Ponto</strong> para iniciar o monitoramento de um cilindro
                ou rede.
              </>
            ) : (
              'Nenhum ponto de monitoramento ativo vinculado ao seu escopo de trabalho.'
            )}
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5 font-semibold">Ponto / Localização</th>
                <th className="px-5 py-3.5 font-semibold">Setor</th>
                <th className="px-5 py-3.5 font-semibold">Gás / Capacidade</th>
                <th className="px-5 py-3.5 font-semibold">Limiares (Normal / Alerta / Crítico)</th>
                <th className="px-5 py-3.5 text-right font-semibold">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {pontos.map((p) => (
                <tr key={p.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4">
                    <p className="font-semibold text-slate-900">{p.nomeIdentificacao}</p>
                    <p className="text-xs text-slate-500">{p.localizacaoEspecifica ?? '—'}</p>
                  </td>
                  <td className="px-5 py-4 text-slate-700">{p.setorNome}</td>
                  <td className="px-5 py-4">
                    <span className="inline-block rounded-md bg-sky-50 px-2 py-0.5 text-xs font-semibold text-sky-800">
                      {TIPO_GAS_LABELS[p.tipoGas]}
                    </span>
                    <p className="mt-1 text-xs text-slate-500">
                      {formatNumber(p.capacidadeNominalLitros, 0)} L
                    </p>
                  </td>
                  <td className="px-5 py-4 text-xs">
                    <div className="flex items-center gap-2 font-medium">
                      <span className="text-emerald-700">
                        {formatNumber(p.pressaoTrabalhoNormalBar, 0)} bar
                      </span>
                      <span className="text-slate-300">/</span>
                      <span className="text-amber-700">
                        {formatNumber(p.pressaoAlertaBar, 0)} bar
                      </span>
                      <span className="text-slate-300">/</span>
                      <span className="text-rose-700">
                        {formatNumber(p.pressaoCriticaBar, 0)} bar
                      </span>
                    </div>
                  </td>
                  <td className="px-5 py-4">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        type="button"
                        onClick={() => setTrocaTarget({ ponto: p, tab: 'registrar' })}
                        className="inline-flex items-center gap-1 rounded-lg bg-sky-50 px-2.5 py-1.5 text-xs font-semibold text-sky-700 hover:bg-sky-100"
                      >
                        <Repeat className="h-3.5 w-3.5" />
                        Trocar Cilindro
                      </button>
                      <button
                        type="button"
                        onClick={() => setTrocaTarget({ ponto: p, tab: 'historico' })}
                        title="Histórico de cilindros"
                        className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100"
                      >
                        <History className="h-3.5 w-3.5" />
                      </button>

                      {canManage && (
                        <>
                          <button
                            type="button"
                            onClick={() => abrirEditar(p)}
                            title="Editar ponto"
                            className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100"
                          >
                            <Pencil className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDesativar(p)}
                            title="Desativar ponto"
                            className="flex h-8 w-8 items-center justify-center rounded-lg border border-rose-200 text-rose-600 hover:bg-rose-50"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Modal Criar / Editar Ponto */}
      {modalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-xs"
          onClick={() => {
            if (!submitting) setModalOpen(false);
          }}
        >
          <div
            className="w-full max-w-xl rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                {editing ? 'Editar Ponto de Monitoramento' : 'Novo Ponto de Monitoramento'}
              </h2>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                disabled={submitting}
                aria-label="Fechar modal"
                className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-100 disabled:opacity-50"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {formError && (
              <AlertBanner variant="error" className="mb-4 text-xs">
                {formError}
              </AlertBanner>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="sm:col-span-2">
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Nome de Identificação *
                  </label>
                  <input
                    type="text"
                    required
                    maxLength={100}
                    value={nomeIdentificacao}
                    onChange={(e) => setNomeIdentificacao(e.target.value)}
                    placeholder="Ex: Cilindro O2 - Leito 02 UTI"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">Setor *</label>
                  <select
                    required
                    value={setorId}
                    onChange={(e) => setSetorId(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  >
                    {setores.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.nome}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Localização Específica
                  </label>
                  <input
                    type="text"
                    maxLength={150}
                    value={localizacaoEspecifica}
                    onChange={(e) => setLocalizacaoEspecifica(e.target.value)}
                    placeholder="Ex: Parede Sul - Box 02"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Tipo de Gás *
                  </label>
                  <select
                    required
                    value={tipoGas}
                    onChange={(e) => setTipoGas(e.target.value as TipoGas)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  >
                    {GAS_OPTIONS.map(([value, label]) => (
                      <option key={value} value={value}>
                        {label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Capacidade Nominal (L) *
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={capacidade}
                    onChange={(e) => setCapacidade(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid gap-3 rounded-xl bg-slate-50 p-3.5 sm:grid-cols-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-emerald-700">
                    Pressão Normal (bar) *
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={pressaoNormal}
                    onChange={(e) => setPressaoNormal(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-amber-700">
                    Pressão Alerta (bar) *
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={pressaoAlerta}
                    onChange={(e) => setPressaoAlerta(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-rose-700">
                    Pressão Crítica (bar) *
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={pressaoCritica}
                    onChange={(e) => setPressaoCritica(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  disabled={submitting}
                  className="rounded-lg border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-50 disabled:opacity-50"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-4 py-2 text-xs font-semibold text-white hover:bg-sky-700 disabled:opacity-60"
                >
                  {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                  {editing ? 'Salvar Alterações' : 'Cadastrar Ponto'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Troca / Histórico de Cilindro */}
      {trocaTarget && (
        <TrocaCilindroModal
          ponto={trocaTarget.ponto}
          initialTab={trocaTarget.tab}
          onClose={() => setTrocaTarget(null)}
        />
      )}
    </div>
  );
}
