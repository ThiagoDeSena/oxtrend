import { NavLink } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  Building2,
  Cpu,
  Gauge,
  KeyRound,
  Layers,
  LogOut,
  Users,
  Wind,
} from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import type { RoleUsuario } from '../../types/auth';

interface NavItem {
  label: string;
  to: string;
  icon: typeof Activity;
  roles: RoleUsuario[];
}

const NAV_ITEMS: NavItem[] = [
  {
    label: 'Dashboard',
    to: '/',
    icon: Activity,
    roles: ['SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR'],
  },
  {
    label: 'Alertas',
    to: '/alertas',
    icon: AlertTriangle,
    roles: ['SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR'],
  },
  {
    label: 'Pontos & Cilindros',
    to: '/pontos',
    icon: Gauge,
    roles: ['SUPER_ADMIN', 'ADMIN_EMPRESA', 'OPERADOR'],
  },
  {
    label: 'Dispositivos IoT',
    to: '/dispositivos',
    icon: Cpu,
    roles: ['SUPER_ADMIN', 'ADMIN_EMPRESA'],
  },
  {
    label: 'Setores',
    to: '/setores',
    icon: Layers,
    roles: ['SUPER_ADMIN', 'ADMIN_EMPRESA'],
  },
  {
    label: 'Usuários',
    to: '/usuarios',
    icon: Users,
    roles: ['SUPER_ADMIN', 'ADMIN_EMPRESA'],
  },
  {
    label: 'Empresas',
    to: '/empresas',
    icon: Building2,
    roles: ['SUPER_ADMIN'],
  },
];

export function Sidebar() {
  const { usuario, logout } = useAuth();
  if (!usuario) return null;

  const visibleItems = NAV_ITEMS.filter((item) => item.roles.includes(usuario.role));

  return (
    <aside className="flex w-64 shrink-0 flex-col bg-slate-900 text-slate-200">
      <div className="flex h-16 items-center gap-2.5 border-b border-slate-800 px-5">
        <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-sky-500/20 text-sky-400">
          <Wind className="h-5 w-5" />
        </div>
        <div>
          <span className="text-lg font-bold tracking-tight text-white">OxTrend</span>
          <p className="text-[11px] text-slate-400">Telemetria IoT & IA</p>
        </div>
      </div>

      <nav className="flex-1 space-y-1 px-3 py-4">
        {visibleItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
                  isActive
                    ? 'bg-sky-600 text-white shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <Icon className="h-4 w-4 shrink-0" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      <div className="space-y-1 border-t border-slate-800 p-3">
        <NavLink
          to="/trocar-senha"
          className={({ isActive }) =>
            `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition ${
              isActive
                ? 'bg-slate-800 text-white'
                : 'text-slate-400 hover:bg-slate-800 hover:text-white'
            }`
          }
        >
          <KeyRound className="h-4 w-4" />
          <span>Alterar Senha</span>
        </NavLink>

        <button
          type="button"
          onClick={logout}
          className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-rose-400 transition hover:bg-rose-500/10 hover:text-rose-300"
        >
          <LogOut className="h-4 w-4" />
          <span>Sair</span>
        </button>
      </div>
    </aside>
  );
}
