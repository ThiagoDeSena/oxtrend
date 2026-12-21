import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { History, Loader2, Repeat, X } from 'lucide-react';
import { trocaCilindroService } from '../../services/trocaCilindroService';
import { getApiErrorMessage } from '../../services/api';
import type { PontoMonitoramentoResponse, TrocaCilindroResponse } from '../../types/ativos';
import {
  formatDateOnly,
  formatDateTime,
  formatNumber,
  TIPO_GAS_LABELS,
} from '../../utils/formatters';
import { AlertBanner } from '../ui/AlertBanner';

interface TrocaCilindroModalProps {
  ponto: PontoMonitoramentoResponse;
  initialTab?: 'registrar' | 'historico';
  onClose: () => void;
}

export function TrocaCilindroModal({
  ponto,
  initialTab = 'registrar',
  onClose,
}: TrocaCilindroModalProps) {
  const [tab, setTab] = useState<'registrar' | 'historico'>(initialTab);
  const [historico, setHistorico] = useState<TrocaCilindroResponse[]>([]);
  const [loadingHistorico, setLoadingHistorico] = useState(true);

  const [numeroSerie, setNumeroSerie] = useState('');
  const [fornecedor, setFornecedor] = useState('');
  const [validadeHidro, setValidadeHidro] = useState('');
  const [pressaoInicial, setPressaoInicial] = useState(String(ponto.pressaoTrabalhoNormalBar));
  const [pressaoRetirada, setPressaoRetirada] = useState('');
  const [observacoes, setObservacoes] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const carregarHistorico = useCallback(async () => {
    setLoadingHistorico(true);
    try {
      const lista = await trocaCilindroService.listarHistorico(ponto.id);
      setHistorico(lista);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar histórico de trocas.'));
    } finally {
      setLoadingHistorico(false);
    }
  }, [ponto.id]);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      setLoadingHistorico(true);
      try {
        const lista = await trocaCilindroService.listarHistorico(ponto.id);
        if (active) {
          setHistorico(lista);
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Erro ao carregar histórico de trocas.'));
        }
      } finally {
        if (active) {
          setLoadingHistorico(false);
        }
      }
    }

    void fetchInitial();
    return () => {
      active = false;
    };
  }, [ponto.id]);

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape' && !submitting) {
        onClose();
      }
    }

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [onClose, submitting]);

  const cilindroAtual = historico.find((t) => t.dataRetirada === null) ?? null;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccessMsg(null);

    const serieNormalizada = numeroSerie.trim().toUpperCase();
    if (!serieNormalizada) {
      setError('O número de série do novo cilindro é obrigatório.');
      return;
    }

    const pInicial = Number(pressaoInicial);
    if (!Number.isFinite(pInicial) || pInicial <= 0) {
      setError('A pressão inicial do novo cilindro deve ser maior que zero.');
      return;
    }

    const pRetirada = pressaoRetirada.trim() !== '' ? Number(pressaoRetirada) : null;
    if (pRetirada !== null && (!Number.isFinite(pRetirada) || pRetirada < 0)) {
      setError('A pressão final de retirada não pode ser negativa.');
      return;
    }

    setSubmitting(true);
    try {
      await trocaCilindroService.registrarTroca({
        pontoMonitoramentoId: ponto.id,
        numeroSerieCilindro: serieNormalizada,
        fornecedorGas: fornecedor.trim() || null,
        dataValidadeTesteHidrostatico: validadeHidro || null,
        pressaoInicialMedidaBar: pInicial,
        pressaoFinalRetiradaBar: pRetirada,
        observacoes: observacoes.trim() || null,
      });

      setNumeroSerie('');
      setFornecedor('');
      setValidadeHidro('');
      setPressaoRetirada('');
      setObservacoes('');
      setSuccessMsg(
        pInicial > ponto.pressaoAlertaBar
          ? 'Troca registrada com sucesso! Incidentes abertos neste ponto foram auto-resolvidos.'
          : 'Troca registrada com sucesso!'
      );
      await carregarHistorico();
      setTab('historico');
    } catch (err) {
      setError(getApiErrorMessage(err, 'Não foi possível registrar a troca de cilindro.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-xs"
      onClick={() => {
        if (!submitting) onClose();
      }}
    >
      <div
        className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-start justify-between border-b border-slate-200 px-6 py-4">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Cilindros — {ponto.nomeIdentificacao}</h2>
            <p className="mt-0.5 text-xs text-slate-500">
              {ponto.setorNome} • {TIPO_GAS_LABELS[ponto.tipoGas]} • Normal{' '}
              {formatNumber(ponto.pressaoTrabalhoNormalBar, 0)} bar
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            disabled={submitting}
            aria-label="Fechar modal"
            className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-100 disabled:opacity-50"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Banner do Cilindro Atual */}
        <div className="border-b border-slate-100 bg-slate-50 px-6 py-3 text-xs">
          {loadingHistorico ? (
            <span className="text-slate-500">Consultando cilindro conectado...</span>
          ) : cilindroAtual ? (
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-slate-700">
                <strong className="text-slate-900">Cilindro Atual:</strong>{' '}
                <span className="font-mono font-bold text-sky-700">
                  {cilindroAtual.numeroSerieCilindro}
                </span>
                {cilindroAtual.fornecedorGas ? ` (${cilindroAtual.fornecedorGas})` : ''}
              </span>
              <span className="text-slate-500">
                Instalado em {formatDateTime(cilindroAtual.dataInstalacao)} • Inicial:{' '}
                {formatNumber(cilindroAtual.pressaoInicialMedidaBar, 1)} bar
              </span>
            </div>
          ) : (
            <span className="text-amber-700">
              Nenhum cilindro registrado neste ponto ainda. Registre a primeira instalação abaixo.
            </span>
          )}
        </div>

        {/* Abas */}
        <div className="flex gap-2 border-b border-slate-200 px-6 pt-3">
          <button
            type="button"
            onClick={() => setTab('registrar')}
            className={`inline-flex items-center gap-1.5 border-b-2 px-3 pb-2.5 text-xs font-semibold transition ${
              tab === 'registrar'
                ? 'border-sky-600 text-sky-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <Repeat className="h-3.5 w-3.5" />
            Registrar Troca
          </button>
          <button
            type="button"
            onClick={() => setTab('historico')}
            className={`inline-flex items-center gap-1.5 border-b-2 px-3 pb-2.5 text-xs font-semibold transition ${
              tab === 'historico'
                ? 'border-sky-600 text-sky-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <History className="h-3.5 w-3.5" />
            Histórico ({historico.length})
          </button>
        </div>

        {/* Conteúdo */}
        <div className="flex-1 overflow-y-auto p-6">
          {error && (
            <AlertBanner variant="error" className="mb-4 text-xs">
              {error}
            </AlertBanner>
          )}

          {successMsg && (
            <AlertBanner variant="success" className="mb-4 text-xs">
              {successMsg}
            </AlertBanner>
          )}

          {tab === 'registrar' ? (
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Nº de Série do Novo Cilindro *
                  </label>
                  <input
                    type="text"
                    required
                    maxLength={50}
                    value={numeroSerie}
                    onChange={(e) => setNumeroSerie(e.target.value)}
                    placeholder="Ex: OX-2026-0003"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Fornecedor de Gás
                  </label>
                  <input
                    type="text"
                    maxLength={100}
                    value={fornecedor}
                    onChange={(e) => setFornecedor(e.target.value)}
                    placeholder="Ex: White Martins"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Pressão Inicial do Novo (bar) *
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    required
                    value={pressaoInicial}
                    onChange={(e) => setPressaoInicial(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Pressão Residual do Cilindro Retirado (bar)
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={pressaoRetirada}
                    onChange={(e) => setPressaoRetirada(e.target.value)}
                    placeholder="Opcional (auditoria IA)"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div className="sm:col-span-2">
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Validade do Teste Hidrostático
                  </label>
                  <input
                    type="date"
                    value={validadeHidro}
                    onChange={(e) => setValidadeHidro(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div className="sm:col-span-2">
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Observações
                  </label>
                  <textarea
                    rows={2}
                    value={observacoes}
                    onChange={(e) => setObservacoes(e.target.value)}
                    placeholder="Motivo da troca, conferência de lacre, etc."
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={onClose}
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
                  Confirmar Troca de Cilindro
                </button>
              </div>
            </form>
          ) : loadingHistorico ? (
            <div className="flex h-40 items-center justify-center text-slate-500">
              <Loader2 className="h-6 w-6 animate-spin text-sky-600" />
            </div>
          ) : historico.length === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500">
              Nenhuma troca de cilindro registrada neste ponto.
            </div>
          ) : (
            <div className="space-y-3">
              {historico.map((t) => {
                const ativo = t.dataRetirada === null;
                return (
                  <div
                    key={t.id}
                    className={`rounded-xl border p-4 text-xs ${
                      ativo ? 'border-sky-200 bg-sky-50/40' : 'border-slate-200 bg-white'
                    }`}
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-sm font-bold text-slate-900">
                          {t.numeroSerieCilindro}
                        </span>
                        <span
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            ativo
                              ? 'bg-emerald-100 text-emerald-700'
                              : 'bg-slate-100 text-slate-600'
                          }`}
                        >
                          {ativo ? 'EM USO' : 'RETIRADO'}
                        </span>
                      </div>
                      <span className="text-slate-500">
                        {t.fornecedorGas ?? 'Fornecedor não informado'}
                      </span>
                    </div>

                    <div className="mt-2 grid gap-1 text-slate-600 sm:grid-cols-2">
                      <p>
                        <strong>Instalação:</strong> {formatDateTime(t.dataInstalacao)} (
                        {formatNumber(t.pressaoInicialMedidaBar, 1)} bar)
                      </p>
                      <p>
                        <strong>Retirada:</strong>{' '}
                        {t.dataRetirada
                          ? `${formatDateTime(t.dataRetirada)} (${
                              t.pressaoFinalRetiradaBar !== null
                                ? `${formatNumber(t.pressaoFinalRetiradaBar, 1)} bar`
                                : 'pressão N/I'
                            })`
                          : '—'}
                      </p>
                      <p>
                        <strong>Operador:</strong> {t.trocadoPorUsuarioNome ?? '—'}
                      </p>
                      <p>
                        <strong>Teste Hidrostático:</strong>{' '}
                        {formatDateOnly(t.dataValidadeTesteHidrostatico)}
                      </p>
                    </div>

                    {t.observacoes && (
                      <p className="mt-2 rounded-md bg-white/80 p-2 text-slate-600">
                        {t.observacoes}
                      </p>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
