import { Building2 } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { NotificationBell } from './NotificationBell';

const ROLE_LABELS = {
  SUPER_ADMIN: 'Super Admin',
  ADMIN_EMPRESA: 'Gestor',
  OPERADOR: 'Operador',
} as const;

export function Header() {
  const { usuario, empresas, activeEmpresaId, activeEmpresaNome, setSelectedEmpresaId } = useAuth();
  if (!usuario) return null;

  return (
    <header className="flex h-16 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-6">
      <div className="flex items-center gap-3">
        <Building2 className="h-4 w-4 text-slate-400" />
        {usuario.role === 'SUPER_ADMIN' ? (
          <div className="flex items-center gap-2">
            <span className="text-xs font-medium uppercase tracking-wider text-slate-400">
              Tenant Ativo:
            </span>
            <select
              value={activeEmpresaId ?? ''}
              onChange={(e) => setSelectedEmpresaId(e.target.value)}
              className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-sm font-medium text-slate-800 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-500/20"
            >
              {empresas.length === 0 ? (
                <option value="">Nenhuma empresa cadastrada</option>
              ) : (
                empresas.map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.nomeFantasia} {!emp.ativo ? '(Inativa)' : ''}
                  </option>
                ))
              )}
            </select>
          </div>
        ) : (
          <span className="text-sm font-semibold text-slate-800">
            {activeEmpresaNome ?? 'Ambiente Monitorado'}
          </span>
        )}
      </div>

      <div className="flex items-center gap-4">
        <NotificationBell />

        <div className="flex items-center gap-3 border-l border-slate-200 pl-4">
          <div className="text-right">
            <p className="text-sm font-semibold leading-tight text-slate-900">{usuario.nome}</p>
            <p className="text-xs text-slate-500">{ROLE_LABELS[usuario.role]}</p>
          </div>
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-sky-100 text-sm font-bold text-sky-700">
            {usuario.nome.charAt(0).toUpperCase()}
          </div>
        </div>
      </div>
    </header>
  );
}
