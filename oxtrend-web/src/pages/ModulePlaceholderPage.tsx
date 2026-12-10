import { useAuth } from '../contexts/AuthContext';
import { Badge } from '../components/ui/Badge';

interface ModulePlaceholderPageProps {
  title: string;
  description: string;
}

export function ModulePlaceholderPage({ title, description }: ModulePlaceholderPageProps) {
  const { usuario, activeEmpresaId, activeEmpresaNome } = useAuth();

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
      <h1 className="text-xl font-bold text-slate-900">{title}</h1>
      <p className="mt-1 text-sm text-slate-500">{description}</p>

      <div className="mt-6 grid gap-3 rounded-lg bg-slate-50 p-4 text-xs text-slate-600 sm:grid-cols-3">
        <div className="flex items-center gap-2">
          <span className="font-semibold text-slate-800">Usuário:</span>
          <span>{usuario?.nome}</span>
          {usuario && <Badge variant="info">{usuario.role}</Badge>}
        </div>
        <div>
          <span className="font-semibold text-slate-800">Empresa Ativa:</span>{' '}
          {activeEmpresaNome ?? 'Nenhuma selecionada'}
        </div>
        <div className="truncate">
          <span className="font-semibold text-slate-800">Tenant ID:</span>{' '}
          {activeEmpresaId ?? '—'}
        </div>
      </div>
    </div>
  );
}
