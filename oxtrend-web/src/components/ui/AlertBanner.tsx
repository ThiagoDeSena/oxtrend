import type { ReactNode } from 'react';
import { AlertCircle, AlertTriangle, CheckCircle2, Info } from 'lucide-react';

export type AlertVariant = 'error' | 'warning' | 'success' | 'info';

interface AlertBannerProps {
  variant?: AlertVariant;
  children: ReactNode;
  className?: string;
}

const VARIANT_STYLES: Record<AlertVariant, { box: string; icon: typeof AlertCircle }> = {
  error: {
    box: 'border-rose-200 bg-rose-50 text-rose-700',
    icon: AlertCircle,
  },
  warning: {
    box: 'border-amber-200 bg-amber-50 text-amber-800',
    icon: AlertTriangle,
  },
  success: {
    box: 'border-emerald-200 bg-emerald-50 text-emerald-700',
    icon: CheckCircle2,
  },
  info: {
    box: 'border-sky-200 bg-sky-50 text-sky-800',
    icon: Info,
  },
};

export function AlertBanner({ variant = 'info', children, className = '' }: AlertBannerProps) {
  const { box, icon: Icon } = VARIANT_STYLES[variant];

  return (
    <div
      role="alert"
      className={`flex items-start gap-2.5 rounded-lg border p-3 text-sm ${box} ${className}`.trim()}
    >
      <Icon className="mt-0.5 h-4 w-4 shrink-0" />
      <div className="min-w-0 flex-1">{children}</div>
    </div>
  );
}
