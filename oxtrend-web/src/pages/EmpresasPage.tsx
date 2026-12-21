import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import {
  Building2,
  Loader2,
  Pencil,
  Plus,
  Power,
  X,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { empresaService } from '../services/empresaService';
import { getApiErrorMessage } from '../services/api';
import type { EmpresaResponse, SegmentoEmpresa } from '../types/empresa';
import { formatCnpj, formatDateTime, SEGMENTO_EMPRESA_LABELS } from '../utils/formatters';
import { AlertBanner } from '../components/ui/AlertBanner';

const SEGMENTO_OPTIONS = Object.entries(SEGMENTO_EMPRESA_LABELS) as [SegmentoEmpresa, string][];

export function EmpresasPage() {
  const { refreshEmpresas } = useAuth();

  const [empresas, setEmpresas] = useState<EmpresaResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<EmpresaResponse | null>(null);
  const [nomeFantasia, setNomeFantasia] = useState('');
  const [razaoSocial, setRazaoSocial] = useState('');
  const [cnpj, setCnpj] = useState('');
  const [segmento, setSegmento] = useState<SegmentoEmpresa>('HOSPITALAR');
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const carregarEmpresas = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const lista = await empresaService.listarTodas();
      setEmpresas(lista);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar empresas.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      setLoading(true);
      setError(null);
      try {
        const lista = await empresaService.listarTodas();
        if (active) {
          setEmpresas(lista);
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Erro ao carregar empresas.'));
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
  }, []);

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
    setNomeFantasia('');
    setRazaoSocial('');
    setCnpj('');
    setSegmento('HOSPITALAR');
    setFormError(null);
    setModalOpen(true);
  };

  const abrirEditar = (emp: EmpresaResponse) => {
    setEditing(emp);
    setNomeFantasia(emp.nomeFantasia);
    setRazaoSocial(emp.razaoSocial);
    setCnpj(formatCnpj(emp.cnpj));
    setSegmento(emp.segmento);
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);

    if (!nomeFantasia.trim() || !razaoSocial.trim()) {
      setFormError('Nome fantasia e razão social são obrigatórios.');
      return;
    }

    const digits = cnpj.replace(/\D/g, '');
    if (digits.length !== 14) {
      setFormError('CNPJ deve conter exatamente 14 dígitos numéricos.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        nomeFantasia: nomeFantasia.trim(),
        razaoSocial: razaoSocial.trim(),
        cnpj: digits,
        segmento,
      };

      if (editing) {
        await empresaService.atualizar(editing.id, payload);
      } else {
        await empresaService.criar(payload);
      }

      setModalOpen(false);
      await Promise.all([carregarEmpresas(), refreshEmpresas()]);
    } catch (err) {
      setFormError(getApiErrorMessage(err, 'Não foi possível salvar a empresa.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleStatus = async (emp: EmpresaResponse) => {
    const acao = emp.ativo ? 'suspender' : 'reativar';
    const aviso = emp.ativo
      ? `Suspender "${emp.nomeFantasia}"? Todos os usuários deste tenant perderão acesso imediatamente.`
      : `Reativar a empresa "${emp.nomeFantasia}"?`;

    if (!window.confirm(aviso)) return;
    setError(null);
    try {
      await empresaService.alterarStatus(emp.id, !emp.ativo);
      await Promise.all([carregarEmpresas(), refreshEmpresas()]);
    } catch (err) {
      setError(getApiErrorMessage(err, `Erro ao ${acao} empresa.`));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Empresas (Tenants)
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Gestão global de hospitais, indústrias e laboratórios conectados à plataforma OxTrend.
          </p>
        </div>

        <button
          type="button"
          onClick={abrirCriar}
          className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-4 py-2 text-xs font-semibold text-white shadow-xs transition hover:bg-sky-700"
        >
          <Plus className="h-4 w-4" />
          Nova Empresa
        </button>
      </div>

      {error && <AlertBanner variant="error">{error}</AlertBanner>}

      {loading ? (
        <div className="flex h-56 items-center justify-center text-slate-500">
          <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
        </div>
      ) : empresas.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Building2 className="mx-auto h-10 w-10 text-slate-400" />
          <p className="mt-3 text-base font-semibold text-slate-800">
            Nenhuma empresa cadastrada.
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5 font-semibold">Empresa</th>
                <th className="px-5 py-3.5 font-semibold">CNPJ</th>
                <th className="px-5 py-3.5 font-semibold">Segmento</th>
                <th className="px-5 py-3.5 font-semibold">Status</th>
                <th className="px-5 py-3.5 font-semibold">Cadastro</th>
                <th className="px-5 py-3.5 text-right font-semibold">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {empresas.map((emp) => (
                <tr key={emp.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4">
                    <p className="font-semibold text-slate-900">{emp.nomeFantasia}</p>
                    <p className="text-xs text-slate-500">{emp.razaoSocial}</p>
                  </td>
                  <td className="px-5 py-4 font-mono text-xs text-slate-700">
                    {formatCnpj(emp.cnpj)}
                  </td>
                  <td className="px-5 py-4 text-xs font-medium text-slate-700">
                    {SEGMENTO_EMPRESA_LABELS[emp.segmento]}
                  </td>
                  <td className="px-5 py-4">
                    <span
                      className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        emp.ativo
                          ? 'bg-emerald-50 text-emerald-700'
                          : 'bg-rose-50 text-rose-700'
                      }`}
                    >
                      {emp.ativo ? 'Ativa' : 'Suspensa'}
                    </span>
                  </td>
                  <td className="px-5 py-4 text-xs text-slate-500">
                    {formatDateTime(emp.createdAt)}
                  </td>
                  <td className="px-5 py-4">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        type="button"
                        onClick={() => abrirEditar(emp)}
                        title="Editar empresa"
                        className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-100"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleToggleStatus(emp)}
                        title={emp.ativo ? 'Suspender empresa' : 'Reativar empresa'}
                        className={`inline-flex items-center gap-1 rounded-lg border px-2.5 py-1.5 text-xs font-semibold ${
                          emp.ativo
                            ? 'border-rose-200 text-rose-600 hover:bg-rose-50'
                            : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                        }`}
                      >
                        <Power className="h-3.5 w-3.5" />
                        {emp.ativo ? 'Suspender' : 'Reativar'}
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
            className="w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                {editing ? 'Editar Empresa' : 'Nova Empresa (Tenant)'}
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
                  Nome Fantasia *
                </label>
                <input
                  type="text"
                  required
                  maxLength={150}
                  value={nomeFantasia}
                  onChange={(e) => setNomeFantasia(e.target.value)}
                  placeholder="Ex: Hospital Regional IFCE"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Razão Social *
                </label>
                <input
                  type="text"
                  required
                  maxLength={200}
                  value={razaoSocial}
                  onChange={(e) => setRazaoSocial(e.target.value)}
                  placeholder="Ex: Hospital Regional LTDA"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">CNPJ *</label>
                  <input
                    type="text"
                    required
                    value={cnpj}
                    onChange={(e) => setCnpj(e.target.value)}
                    placeholder="00.000.000/0001-00"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Segmento *
                  </label>
                  <select
                    value={segmento}
                    onChange={(e) => setSegmento(e.target.value as SegmentoEmpresa)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  >
                    {SEGMENTO_OPTIONS.map(([value, label]) => (
                      <option key={value} value={value}>
                        {label}
                      </option>
                    ))}
                  </select>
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
                  {editing ? 'Salvar Alterações' : 'Cadastrar Empresa'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
