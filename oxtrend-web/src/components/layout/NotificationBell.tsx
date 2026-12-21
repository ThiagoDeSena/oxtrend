import { useCallback, useEffect, useRef, useState } from 'react';
import { Bell, Check, AlertTriangle, ChevronDown, Info, ShieldAlert } from 'lucide-react';
import { alertaService } from '../../services/alertaService';
import type { InboxNotificacaoResponse, NivelSeveridade } from '../../types/alerta';

function severityIcon(nivel: NivelSeveridade) {
  if (nivel === 'CRITICO') return <ShieldAlert className="h-4 w-4 shrink-0 text-rose-600" />;
  if (nivel === 'ALERTA') return <AlertTriangle className="h-4 w-4 shrink-0 text-amber-500" />;
  return <Info className="h-4 w-4 shrink-0 text-sky-600" />;
}

export function NotificationBell() {
  const [open, setOpen] = useState(false);
  const [naoLidas, setNaoLidas] = useState(0);
  const [itens, setItens] = useState<InboxNotificacaoResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  const carregarInbox = useCallback(async () => {
    setLoading(true);
    try {
      const lista = await alertaService.listarMinhaInbox();
      setItens(lista);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;

    async function syncCount() {
      try {
        const total = await alertaService.contarNaoLidas();
        if (active) setNaoLidas(total);
      } catch {
        // Ignora erro transitório no polling
      }
    }

    void syncCount();
    const interval = window.setInterval(() => {
      void syncCount();
    }, 30_000);

    return () => {
      active = false;
      window.clearInterval(interval);
    };
  }, []);

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false);
        setExpandedId(null);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const toggleOpen = async () => {
    const next = !open;
    setOpen(next);
    if (!next) {
      setExpandedId(null);
    } else {
      await carregarInbox();
    }
  };

  const toggleExpandItem = (destinatarioId: string) => {
    setExpandedId((prev) => (prev === destinatarioId ? null : destinatarioId));
  };

  const handleMarcarLida = async (destinatarioId: string) => {
    await alertaService.marcarComoLida(destinatarioId);
    setItens((prev) =>
      prev.map((item) =>
        item.destinatarioId === destinatarioId
          ? { ...item, lidoEm: new Date().toISOString(), statusEntrega: 'LIDO' }
          : item
      )
    );
    setNaoLidas((prev) => Math.max(0, prev - 1));
  };

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={toggleOpen}
        aria-label="Notificações"
        aria-expanded={open}
        className="relative flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-100 hover:text-slate-900"
      >
        <Bell className="h-4 w-4" />
        {naoLidas > 0 && (
          <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-rose-600 px-1 text-[11px] font-bold text-white">
            {naoLidas > 99 ? '99+' : naoLidas}
          </span>
        )}
      </button>

      {open && (
        <div className="fixed inset-x-3 top-16 z-50 rounded-xl border border-slate-200 bg-white shadow-xl sm:absolute sm:inset-x-auto sm:right-0 sm:top-auto sm:mt-2 sm:w-96">
          <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
            <span className="text-sm font-semibold text-slate-900">Notificações</span>
            <span className="text-xs text-slate-500">{naoLidas} não lida(s)</span>
          </div>

          <div className="max-h-[70vh] divide-y divide-slate-100 overflow-y-auto sm:max-h-96">
            {loading ? (
              <div className="p-6 text-center text-sm text-slate-500">Carregando...</div>
            ) : itens.length === 0 ? (
              <div className="p-6 text-center text-sm text-slate-500">
                Nenhuma notificação recebida até o momento.
              </div>
            ) : (
              itens.map((item) => {
                const naoLida = item.lidoEm === null;
                const isExpanded = expandedId === item.destinatarioId;

                return (
                  <div
                    key={item.destinatarioId}
                    role="button"
                    tabIndex={0}
                    aria-expanded={isExpanded}
                    onClick={() => toggleExpandItem(item.destinatarioId)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        toggleExpandItem(item.destinatarioId);
                      }
                    }}
                    className={`group flex cursor-pointer gap-3 px-4 py-3 text-left transition-colors duration-150 focus:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-sky-500 ${
                      naoLida
                        ? 'bg-sky-50/60 hover:bg-sky-50'
                        : 'bg-white hover:bg-slate-50'
                    }`}
                  >
                    <div className="mt-0.5">{severityIcon(item.nivelSeveridade)}</div>

                    <div className="min-w-0 flex-1">
                      <div className="flex items-start justify-between gap-1.5">
                        <p
                          className={`text-sm font-semibold leading-snug text-slate-900 ${
                            isExpanded
                              ? 'break-words'
                              : 'line-clamp-1 break-words group-focus-within:line-clamp-none [@media(hover:hover)]:group-hover:line-clamp-none'
                          }`}
                        >
                          {item.titulo}
                        </p>
                        {/* Indicador sutil de toque para telas mobile/touch */}
                        <ChevronDown
                          className={`mt-0.5 h-3.5 w-3.5 shrink-0 text-slate-400 transition-transform duration-150 sm:hidden ${
                            isExpanded ? 'rotate-180 text-sky-600' : ''
                          }`}
                        />
                      </div>

                      <p
                        className={`mt-0.5 text-xs leading-relaxed text-slate-600 ${
                          isExpanded
                            ? 'break-words'
                            : 'line-clamp-2 break-words group-focus-within:line-clamp-none [@media(hover:hover)]:group-hover:line-clamp-none'
                        }`}
                      >
                        {item.mensagem}
                      </p>

                      <div className="mt-1.5 flex flex-wrap items-center justify-between gap-x-2 gap-y-1 text-[11px] text-slate-400">
                        <span className="font-medium text-slate-500">
                          {item.pontoMonitoramentoNome}
                          {item.pressaoNoMomentoBar !== null && (
                            <span className="ml-1.5 text-slate-400">
                              • {item.pressaoNoMomentoBar.toFixed(2)} bar
                            </span>
                          )}
                        </span>
                        <span className="shrink-0">
                          {new Date(item.createdAt).toLocaleString('pt-BR')}
                        </span>
                      </div>
                    </div>

                    {naoLida && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          void handleMarcarLida(item.destinatarioId);
                        }}
                        title="Marcar como lida"
                        aria-label="Marcar como lida"
                        className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-md text-sky-700 transition hover:bg-sky-100"
                      >
                        <Check className="h-4 w-4" />
                      </button>
                    )}
                  </div>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
}
