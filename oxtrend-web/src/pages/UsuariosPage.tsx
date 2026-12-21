import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import {
  Bell,
  BellOff,
  Loader2,
  Plus,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { usuarioService } from '../services/usuarioService';
import { setorService } from '../services/setorService';
import { getApiErrorMessage } from '../services/api';
import type { UsuarioResponse } from '../types/usuario';
import type { SetorResponse } from '../types/setor';
import type { RoleUsuario } from '../types/auth';
import { AlertBanner } from '../components/ui/AlertBanner';
import { FormInput } from '../components/ui/FormInput';

const ROLE_BADGE: Record<RoleUsuario, { label: string; style: string }> = {
  SUPER_ADMIN: { label: 'Super Admin', style: 'bg-purple-100 text-purple-800' },
  ADMIN_EMPRESA: { label: 'Gestor', style: 'bg-sky-100 text-sky-800' },
  OPERADOR: { label: 'Operador', style: 'bg-slate-100 text-slate-700' },
};

const E164_REGEX = /^\+[1-9][0-9]{7,14}$/;

export function UsuariosPage() {
  const { usuario: currentUser, activeEmpresaId } = useAuth();
  const isSuperAdmin = currentUser?.role === 'SUPER_ADMIN';

  const [usuarios, setUsuarios] = useState<UsuarioResponse[]>([]);
  const [setores, setSetores] = useState<SetorResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [nome, setNome] = useState('');
  const [email, setEmail] = useState('');
  const [telefoneE164, setTelefoneE164] = useState('');
  const [senhaTemporaria, setSenhaTemporaria] = useState('');
  const [role, setRole] = useState<RoleUsuario>('OPERADOR');
  const [setorId, setSetorId] = useState('');
  const [recebeAlertas, setRecebeAlertas] = useState(true);
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const carregarDados = useCallback(async () => {
    if (isSuperAdmin && !activeEmpresaId) {
      setUsuarios([]);
      setSetores([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const [listaUsers, listaSetores] = await Promise.all([
        usuarioService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
        setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
      ]);
      setUsuarios(listaUsers);
      setSetores(listaSetores);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao carregar usuários.'));
    } finally {
      setLoading(false);
    }
  }, [isSuperAdmin, activeEmpresaId]);

  useEffect(() => {
    let active = true;

    async function fetchInitial() {
      if (isSuperAdmin && !activeEmpresaId) {
        setUsuarios([]);
        setSetores([]);
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);
      try {
        const [listaUsers, listaSetores] = await Promise.all([
          usuarioService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
          setorService.listarAtivos(isSuperAdmin ? activeEmpresaId : undefined),
        ]);
        if (active) {
          setUsuarios(listaUsers);
          setSetores(listaSetores);
        }
      } catch (err) {
        if (active) {
          setError(getApiErrorMessage(err, 'Erro ao carregar usuários.'));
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
    setNome('');
    setEmail('');
    setTelefoneE164('');
    setSenhaTemporaria('');
    setRole('OPERADOR');
    setSetorId('');
    setRecebeAlertas(true);
    setFormError(null);
    setSuccessMsg(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);

    if (!nome.trim()) {
      setFormError('Nome é obrigatório.');
      return;
    }

    const foneLimpo = telefoneE164.trim();
    if (foneLimpo && !E164_REGEX.test(foneLimpo)) {
      setFormError('Telefone inválido. Use o formato internacional E.164 (ex: +5585999990002).');
      return;
    }

    if (senhaTemporaria.length < 8) {
      setFormError('A senha temporária deve ter no mínimo 8 caracteres.');
      return;
    }

    setSubmitting(true);
    try {
      const criandoSuperAdmin = role === 'SUPER_ADMIN';
      await usuarioService.criar({
        empresaId: criandoSuperAdmin ? null : isSuperAdmin ? activeEmpresaId : undefined,
        setorId: criandoSuperAdmin ? null : setorId || null,
        nome: nome.trim(),
        email: email.trim(),
        telefoneE164: foneLimpo || null,
        senhaTemporaria,
        role,
        recebeAlertas: criandoSuperAdmin ? false : recebeAlertas,
      });

      setModalOpen(false);
      if (criandoSuperAdmin) {
        setSuccessMsg(
          'Usuário Super Admin global criado com sucesso! Ele não é listado na tabela abaixo por não pertencer a uma empresa específica.'
        );
      }
      await carregarDados();
    } catch (err) {
      setFormError(getApiErrorMessage(err, 'Não foi possível cadastrar o usuário.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDesativar = async (u: UsuarioResponse) => {
    if (
      !window.confirm(
        `Desativar o usuário "${u.nome}"? O acesso dele será revogado imediatamente.`
      )
    ) {
      return;
    }
    setError(null);
    setSuccessMsg(null);
    try {
      await usuarioService.desativar(u.id);
      await carregarDados();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Erro ao desativar usuário.'));
    }
  };

  if (isSuperAdmin && !activeEmpresaId) {
    return (
      <AlertBanner variant="warning" className="p-5">
        Selecione uma empresa no seletor <strong>Tenant Ativo</strong> para gerenciar os usuários.
      </AlertBanner>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Usuários e Permissões
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Cadastre gestores e operadores com escopo opcional por setor e assinatura de alertas.
          </p>
        </div>

        <button
          type="button"
          onClick={abrirCriar}
          className="inline-flex items-center gap-2 rounded-lg bg-sky-600 px-4 py-2 text-xs font-semibold text-white shadow-xs transition hover:bg-sky-700"
        >
          <Plus className="h-4 w-4" />
          Novo Usuário
        </button>
      </div>

      {error && <AlertBanner variant="error">{error}</AlertBanner>}
      {successMsg && <AlertBanner variant="success">{successMsg}</AlertBanner>}

      {loading ? (
        <div className="flex h-56 items-center justify-center text-slate-500">
          <Loader2 className="h-7 w-7 animate-spin text-sky-600" />
        </div>
      ) : usuarios.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Users className="mx-auto h-10 w-10 text-slate-400" />
          <p className="mt-3 text-base font-semibold text-slate-800">
            Nenhum usuário ativo nesta empresa.
          </p>
          <p className="mt-1 text-sm text-slate-500">
            Clique em <strong>Novo Usuário</strong> para cadastrar um gestor ou operador.
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-xs">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5 font-semibold">Usuário</th>
                <th className="px-5 py-3.5 font-semibold">Perfil</th>
                <th className="px-5 py-3.5 font-semibold">Escopo (Setor)</th>
                <th className="px-5 py-3.5 font-semibold">Alertas</th>
                <th className="px-5 py-3.5 font-semibold">Primeiro Acesso</th>
                <th className="px-5 py-3.5 text-right font-semibold">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {usuarios.map((u) => {
                const badge = ROLE_BADGE[u.role];
                const isSelf = u.id === currentUser?.id;

                return (
                  <tr key={u.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-4">
                      <p className="font-semibold text-slate-900">{u.nome}</p>
                      <p className="text-xs text-slate-500">
                        {u.email}
                        {u.telefoneE164 ? ` • ${u.telefoneE164}` : ''}
                      </p>
                    </td>
                    <td className="px-5 py-4">
                      <span
                        className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-semibold ${badge.style}`}
                      >
                        {badge.label}
                      </span>
                    </td>
                    <td className="px-5 py-4 text-xs text-slate-600">
                      {u.setorNome ?? 'Toda a empresa'}
                    </td>
                    <td className="px-5 py-4">
                      {u.recebeAlertas ? (
                        <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700">
                          <Bell className="h-3.5 w-3.5" />
                          Sim
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 text-xs text-slate-400">
                          <BellOff className="h-3.5 w-3.5" />
                          Não
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4 text-xs">
                      {u.precisaTrocarSenha ? (
                        <span className="rounded-full bg-amber-50 px-2 py-0.5 font-medium text-amber-700">
                          Troca pendente
                        </span>
                      ) : (
                        <span className="text-slate-500">Concluído</span>
                      )}
                    </td>
                    <td className="px-5 py-4 text-right">
                      <button
                        type="button"
                        disabled={isSelf}
                        onClick={() => handleDesativar(u)}
                        title={
                          isSelf
                            ? 'Você não pode desativar o próprio usuário'
                            : 'Desativar usuário'
                        }
                        className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-rose-200 text-rose-600 hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-40"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </td>
                  </tr>
                );
              })}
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
              <h2 className="text-lg font-bold text-slate-900">Novo Usuário</h2>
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
                    Nome Completo *
                  </label>
                  <input
                    type="text"
                    required
                    maxLength={150}
                    value={nome}
                    onChange={(e) => setNome(e.target.value)}
                    placeholder="Ex: Enf. Carla Souza"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    E-mail *
                  </label>
                  <input
                    type="email"
                    required
                    maxLength={255}
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="carla@hospital.com.br"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Telefone (E.164)
                  </label>
                  <input
                    type="text"
                    maxLength={16}
                    value={telefoneE164}
                    onChange={(e) => setTelefoneE164(e.target.value)}
                    placeholder="+5585999990002"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Perfil (RBAC) *
                  </label>
                  <select
                    value={role}
                    onChange={(e) => setRole(e.target.value as RoleUsuario)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none"
                  >
                    <option value="OPERADOR">Operador</option>
                    <option value="ADMIN_EMPRESA">Gestor da Empresa</option>
                    {isSuperAdmin && <option value="SUPER_ADMIN">Super Admin (Global)</option>}
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Restringir a um Setor
                  </label>
                  <select
                    disabled={role === 'SUPER_ADMIN'}
                    value={role === 'SUPER_ADMIN' ? '' : setorId}
                    onChange={(e) => setSetorId(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-sky-500 focus:outline-none disabled:bg-slate-100"
                  >
                    <option value="">Acesso a toda a empresa</option>
                    {setores.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.nome}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="sm:col-span-2">
                  <FormInput
                    id="senhaTemporaria"
                    label="Senha Temporária (mín. 8 caracteres) *"
                    type="password"
                    required
                    minLength={8}
                    maxLength={100}
                    value={senhaTemporaria}
                    onChange={(e) => setSenhaTemporaria(e.target.value)}
                    placeholder="O usuário será obrigado a alterar no 1º login"
                  />
                </div>
              </div>

              <label
                className={`flex items-center gap-2.5 rounded-lg bg-slate-50 p-3 text-xs font-medium ${
                  role === 'SUPER_ADMIN' ? 'opacity-60' : 'text-slate-700'
                }`}
              >
                <input
                  type="checkbox"
                  disabled={role === 'SUPER_ADMIN'}
                  checked={role === 'SUPER_ADMIN' ? false : recebeAlertas}
                  onChange={(e) => setRecebeAlertas(e.target.checked)}
                  className="h-4 w-4 rounded border-slate-300 text-sky-600 focus:ring-sky-500"
                />
                Receber notificações de alertas no sino do sistema (conforme escopo de setor)
              </label>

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
                  Cadastrar Usuário
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
