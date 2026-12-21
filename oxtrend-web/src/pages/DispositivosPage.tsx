import { useCallback, useEffect, useMemo, useState } from 'react';
import type { FormEvent } from 'react';
import {
  Cpu,
  Link2,
  Loader2,
  Plus,
  Trash2,
  Unlink,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { dispositivoService } from '../services/dispositivoService';
import { pontoService } from '../services/pontoService';
import { getApiErrorMessage } from '../services/api';
import type { DispositivoResponse, PontoMonitoramentoResponse } from '../types/ativos';
import { formatRelativeTime } from '../utils/formatters';
import { AlertBanner } from '../components/ui/AlertBanner';

const MAC_REGEX = /^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$/;

export function DispositivosPage() {
  const { usuario, activeEmpresaId } = useAuth();
  const isSuperAdmin = usuario?.role === 'SUPER_ADMIN';

  const [dispositivos, setDispositivos] = useState<DispositivoResponse[]>([]);
  const [pontos, setPontos] = useState<PontoMonitoramentoResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Modal Criar
  const [createOpen, setCreateOpen] = useState(false);
  const [macAddress, setMacAddress] = useState('');
  const [versaoFirmware, setVersaoFirmware] = useState('v1.0.0-oxtrend');
  const [pontoIdCreate, setPontoIdCreate] = useState('');
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Modal Vincular
  const [vincularTarget, setVincularTarget] = useState<DispositivoResponse | null>(null);
  const [pontoIdVincular, setPontoIdVincular] = useState('');

  const carregarDados = useCallback(async () => {
    if (isSuperAdmin && !activeEmpresaId) {
      setDispositivos([]);
      setPontos([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const [listaDisp, listaPontos] = await Promise.all([
        dispositivoService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
        pontoService.listarAtivos({ empresaId: isSuperAdmin ? activeEmpresaId : undefined }),
      ]);
      setDispositivos(listaDisp);
      setPontos(listaPontos);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar dispositivos IoT.'));
    } finally {
      setLoading(false);
    }
  }, [isSuperAdmin, activeEmpresaId]);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      if (isSuperAdmin && !activeEmpresaId) {
        setDispositivos([]);
        setPontos([]);
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const [listaDisp, listaPontos] = await Promise.all([
          dispositivoService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
          pontoService.listarAtivos({ empresaId: isSuperAdmin ? activeEmpresaId : undefined }),
        ]);
        if (active) {
          setDispositivos(listaDisp);
          setPontos(listaPontos);
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Erro ao carregar dispositivos IoT.'));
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
    if (!createOpen && !vincularTarget) return;

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape' && !submitting) {
        setCreateOpen(false);
        setVincularTarget(null);
      }
    }

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [createOpen, vincularTarget, submitting]);

  const pontosLivres = useMemo(() => {
    const ocupados = new Set(
      dispositivos.map((d) => d.pontoMonitoramentoId).filter((id): id is string => Boolean(id))
    );
    return pontos.filter((p) => !ocupados.has(p.id));
  }, [dispositivos, pontos]);

  const abrirCriar = () => {
    setMacAddress('');
    setVersaoFirmware('v1.0.0-oxtrend');
    setPontoIdCreate('');
    setFormError(null);
    setCreateOpen(true);
  };

  const handleCriar = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);

    const macLimpo = macAddress.trim().toUpperCase();
    if (!MAC_REGEX.test(macLimpo)) {
      setFormError('MAC Address inválido. Use o formato XX:XX:XX:XX:XX:XX (ex: AA:BB:CC:DD:EE:02).');
      return;
    }

    setSubmitting(true);
    try {
      await dispositivoService.criar({
        empresaId: isSuperAdmin ? activeEmpresaId : undefined,
        pontoMonitoramentoId: pontoIdCreate || null,
        macAddress: macLimpo,
        versaoFirmware: versaoFirmware.trim() || null,
      });
      setCreateOpen(false);
      await carregarDados();
    } catch (err) {
      setFormError(getApiErrorMessage(err, 'Não foi possível cadastrar o dispositivo.'));
    } finally {
      setSubmitting(false);
    }
  };

  const abrirVincular = (disp: DispositivoResponse) => {
    setVincularTarget(disp);
    setPontoIdVincular(pontosLivres[0]?.id ?? '');
    setFormError(null);
  };

  const handleVincular = async (e: FormEvent) => {
    e.preventDefault();
    if (!vincularTarget || !pontoIdVincular) return;

    setSubmitting(true);
    setFormError(null);
    try {
      await dispositivoService.vincularPonto(vincularTarget.id, pontoIdVincular);
      setVincularTarget(null);
      await carregarDados();
    } catch (err) {
      setFormError(getApiErrorMessage(err, 'Erro ao vincular dispositivo ao ponto.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDesvincular = async (disp: DispositivoResponse) => {
    if (!window.confirm(`Mover o dispositivo ${disp.macAddress} para estoque (desvincular)?`)) {
      return;
    }
    setError(null);
    try {
      await dispositivoService.desvincularPonto(disp.id);
      await carregarDados();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao desvincular dispositivo.'));
    }
  };

  const handleDesativar = async (disp: DispositivoResponse) => {
    if (
      !window.confirm(
        `Desativar o dispositivo ${disp.macAddress}? Ele será marcado como OFFLINE e o ponto vinculado será liberado.`
      )
    ) {
      return;
    }
    setError(null);
    try {
      await dispositivoService.desativar(disp.id);
      await carregarDados();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao desativar dispositivo.'));
    }
  };

  if (isSuperAdmin && !activeEmpresaId) {
    return (
      <AlertBanner variant="warning" className="p-5">
        Selecione uma empresa no seletor <strong>Tenant Ativo</strong> para gerenciar os
        dispositivos IoT.
      </AlertBanner>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Dispositivos IoT (ESP32 / WT32-ETH01)
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Cadastre placas pelo MAC Address e gerencie o vínculo 1:1 com os pontos de
            monitoramento.
          </p>
        </div>

        <button
          type="button"
          onClick={abrirCriar}
          className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-4 py-2 text-xs font-semibold text-white shadow-xs transition hover:bg-sky-700"
        >
          <Plus className="h-4 w-4" />
          Novo Dispositivo
        </button>
      </div>

      {error && <AlertBanner variant="error">{error}</AlertBanner>}

      {loading ? (
        <div className="flex h-56 items-center justify-center text-slate-500">
          <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
        </div>
      ) : dispositivos.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Cpu className="mx-auto h-10 w-10 text-slate-400" />
          <p className="mt-3 text-base font-semibold text-slate-800">
            Nenhum dispositivo IoT cadastrado.
          </p>
          <p className="mt-1 text-sm text-slate-500">
            Clique em <strong>Novo Dispositivo</strong> para registrar uma placa pelo MAC Address.
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5 font-semibold">MAC Address</th>
                <th className="px-5 py-3.5 font-semibold">Ponto Vinculado</th>
                <th className="px-5 py-3.5 font-semibold">Firmware</th>
                <th className="px-5 py-3.5 font-semibold">Conexão</th>
                <th className="px-5 py-3.5 font-semibold">Último Heartbeat</th>
                <th className="px-5 py-3.5 text-right font-semibold">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {dispositivos.map((d) => {
                const online = d.statusConexao === 'ONLINE';
                return (
                  <tr key={d.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-4 font-mono text-xs font-bold text-slate-900">
                      {d.macAddress}
                    </td>
                    <td className="px-5 py-4">
                      {d.pontoMonitoramentoNome ? (
                        <span className="font-medium text-slate-800">
                          {d.pontoMonitoramentoNome}
                        </span>
                      ) : (
                        <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-500">
                          Em estoque
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4 font-mono text-xs text-slate-600">
                      {d.versaoFirmware ?? '—'}
                    </td>
                    <td className="px-5 py-4">
                      <span
                        className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          online
                            ? 'bg-emerald-50 text-emerald-700'
                            : d.statusConexao === 'MANUTENCAO'
                              ? 'bg-amber-50 text-amber-700'
                              : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {online ? <Wifi className="h-3.5 w-3.5" /> : <WifiOff className="h-3.5 w-3.5" />}
                        {d.statusConexao}
                      </span>
                    </td>
                    <td className="px-5 py-4 text-xs text-slate-500">
                      {formatRelativeTime(d.ultimaComunicacao)}
                    </td>
                    <td className="px-5 py-4">
                      <div className="flex items-center justify-end gap-1.5">
                        {d.pontoMonitoramentoId ? (
                          <button
                            type="button"
                            onClick={() => handleDesvincular(d)}
                            className="inline-flex items-center gap-1 rounded-lg border border-amber-200 bg-amber-50 px-2.5 py-1.5 text-xs font-semibold text-amber-800 hover:bg-amber-100"
                          >
                            <Unlink className="h-3.5 w-3.5" />
                            Desvincular
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={() => abrirVincular(d)}
                            disabled={pontosLivres.length === 0}
                            title={
                              pontosLivres.length === 0
                                ? 'Não há pontos de monitoramento livres'
                                : ''
                            }
                            className="inline-flex items-center gap-1 rounded-lg bg-sky-50 px-2.5 py-1.5 text-xs font-semibold text-sky-700 hover:bg-sky-100 disabled:cursor-not-allowed disabled:opacity-50"
                          >
                            <Link2 className="h-3.5 w-3.5" />
                            Vincular Ponto
                          </button>
                        )}

                        <button
                          type="button"
                          onClick={() => handleDesativar(d)}
                          title="Desativar hardware"
                          className="flex h-8 w-8 items-center justify-center rounded-lg border border-rose-200 text-rose-600 hover:bg-rose-50"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {/* Modal Criar Dispositivo */}
      {createOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-xs"
          onClick={() => {
            if (!submitting) setCreateOpen(false);
          }}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">Novo Dispositivo IoT</h2>
              <button
                type="button"
                onClick={() => setCreateOpen(false)}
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

            <form onSubmit={handleCriar} className="space-y-4">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  MAC Address (XX:XX:XX:XX:XX:XX) *
                </label>
                <input
                  type="text"
                  required
                  value={macAddress}
                  onChange={(e) => setMacAddress(e.target.value)}
                  placeholder="AA:BB:CC:DD:EE:02"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-sm uppercase focus:border-sky-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Versão do Firmware
                </label>
                <input
                  type="text"
                  maxLength={30}
                  value={versaoFirmware}
                  onChange={(e) => setVersaoFirmware(e.target.value)}
                  placeholder="v1.0.0-oxtrend"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-sm focus:border-sky-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Ponto de Monitoramento (opcional)
                </label>
                <select
                  value={pontoIdCreate}
                  onChange={(e) => setPontoIdCreate(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                >
                  <option value="">Manter em estoque (sem vínculo)</option>
                  {pontosLivres.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.nomeIdentificacao} ({p.setorNome})
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setCreateOpen(false)}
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
                  Cadastrar Dispositivo
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Vincular a Ponto */}
      {vincularTarget && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-xs"
          onClick={() => {
            if (!submitting) setVincularTarget(null);
          }}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                Vincular {vincularTarget.macAddress}
              </h2>
              <button
                type="button"
                onClick={() => setVincularTarget(null)}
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

            <form onSubmit={handleVincular} className="space-y-4">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Selecione o Ponto Livre *
                </label>
                <select
                  required
                  value={pontoIdVincular}
                  onChange={(e) => setPontoIdVincular(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                >
                  {pontosLivres.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.nomeIdentificacao} ({p.setorNome})
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setVincularTarget(null)}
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
                  Confirmar Vínculo
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
