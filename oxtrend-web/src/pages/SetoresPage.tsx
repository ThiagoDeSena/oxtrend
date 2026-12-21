import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Layers, Loader2, Pencil, Plus, Trash2, X } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { setorService } from '../services/setorService';
import { getApiErrorMessage } from '../services/api';
import type { SetorResponse } from '../types/setor';
import { AlertBanner } from '../components/ui/AlertBanner';

export function SetoresPage() {
  const { usuario, activeEmpresaId } = useAuth();
  const isSuperAdmin = usuario?.role === 'SUPER_ADMIN';

  const [setores, setSetores] = useState<SetorResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<SetorResponse | null>(null);
  const [nome, setNome] = useState('');
  const [centroDeCusto, setCentroDeCusto] = useState('');
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const carregarSetores = useCallback(async () => {
    if (isSuperAdmin && !activeEmpresaId) {
      setSetores([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const lista = await setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined);
      setSetores(lista);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar setores.'));
    } finally {
      setLoading(false);
    }
  }, [isSuperAdmin, activeEmpresaId]);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      if (isSuperAdmin && !activeEmpresaId) {
        setSetores([]);
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const lista = await setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined);
        if (active) {
          setSetores(lista);
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Erro ao carregar setores.'));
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
    setNome('');
    setCentroDeCusto('');
    setFormError(null);
    setModalOpen(true);
  };

  const abrirEditar = (setor: SetorResponse) => {
    setEditing(setor);
    setNome(setor.nome);
    setCentroDeCusto(setor.centroDeCusto ?? '');
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);

    if (!nome.trim()) {
      setFormError('Nome do setor é obrigatório.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        empresaId: isSuperAdmin ? activeEmpresaId : undefined,
        nome: nome.trim(),
        centroDeCusto: centroDeCusto.trim() || null,
      };

      if (editing) {
        await setorService.atualizar(editing.id, payload);
      } else {
        await setorService.criar(payload);
      }

      setModalOpen(false);
      await carregarSetores();
    } catch (err) {
      setFormError(getApiErrorMessage(err, 'Não foi possível salvar o setor.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDesativar = async (setor: SetorResponse) => {
    if (!window.confirm(`Desativar o setor "${setor.nome}"?`)) return;
    setError(null);
    try {
      await setorService.desativar(setor.id);
      await carregarSetores();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao desativar setor.'));
    }
  };

  if (isSuperAdmin && !activeEmpresaId) {
    return (
      <AlertBanner variant="warning" className="p-5">
        Selecione uma empresa no seletor <strong>Tenant Ativo</strong> para gerenciar os setores.
      </AlertBanner>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Setores</h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Organize alas hospitalares, centros cirúrgicos ou linhas industriais da empresa.
          </p>
        </div>

        <button
          type="button"
          onClick={abrirCriar}
          className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-4 py-2 text-xs font-semibold text-white shadow-xs transition hover:bg-sky-700"
        >
          <Plus className="h-4 w-4" />
          Novo Setor
        </button>
      </div>

      {error && <AlertBanner variant="error">{error}</AlertBanner>}

      {loading ? (
        <div className="flex h-56 items-center justify-center text-slate-500">
          <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
        </div>
      ) : setores.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Layers className="mx-auto h-10 w-10 text-slate-400" />
          <p className="mt-3 text-base font-semibold text-slate-800">Nenhum setor ativo.</p>
          <p className="mt-1 text-sm text-slate-500">
            Clique em <strong>Novo Setor</strong> para cadastrar a primeira área monitorada.
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5 font-semibold">Nome do Setor</th>
                <th className="px-5 py-3.5 font-semibold">Centro de Custo</th>
                <th className="px-5 py-3.5 text-right font-semibold">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {setores.map((s) => (
                <tr key={s.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4 font-semibold text-slate-900">{s.nome}</td>
                  <td className="px-5 py-4 font-mono text-xs text-slate-600">
                    {s.centroDeCusto ?? '—'}
                  </td>
                  <td className="px-5 py-4">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        type="button"
                        onClick={() => abrirEditar(s)}
                        title="Editar setor"
                        className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDesativar(s)}
                        title="Desativar setor"
                        className="flex h-8 w-8 items-center justify-center rounded-lg border border-rose-200 text-rose-600 hover:bg-rose-50"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {modalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-xs"
          onClick={() => {
            if (!submitting) setModalOpen(false);
          }}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                {editing ? 'Editar Setor' : 'Novo Setor'}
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
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Nome do Setor *
                </label>
                <input
                  type="text"
                  required
                  maxLength={100}
                  value={nome}
                  onChange={(e) => setNome(e.target.value)}
                  placeholder="Ex: Centro Cirúrgico"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Centro de Custo
                </label>
                <input
                  type="text"
                  maxLength={50}
                  value={centroDeCusto}
                  onChange={(e) => setCentroDeCusto(e.target.value)}
                  placeholder="Ex: CC-CIR-02"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                />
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
                  {editing ? 'Salvar' : 'Cadastrar Setor'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
