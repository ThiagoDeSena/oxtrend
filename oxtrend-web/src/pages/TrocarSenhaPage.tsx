import { useState } from 'react';
import type { FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { KeyRound, LogOut } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { getApiErrorMessage } from '../services/api';
import { AlertBanner } from '../components/ui/AlertBanner';
import { Button } from '../components/ui/Button';
import { FormInput } from '../components/ui/FormInput';

export function TrocarSenhaPage() {
  const { usuario, trocarSenha, logout } = useAuth();
  const navigate = useNavigate();

  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirmarSenha, setConfirmarSenha] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const obrigatoria = Boolean(usuario?.precisaTrocarSenha);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    if (novaSenha.length < 8) {
      setError('A nova senha deve ter no mínimo 8 caracteres.');
      return;
    }

    if (novaSenha !== confirmarSenha) {
      setError('A confirmação da nova senha não confere.');
      return;
    }

    setSubmitting(true);
    try {
      await trocarSenha({ senhaAtual, novaSenha });
      setSuccess(true);
      setTimeout(() => navigate('/', { replace: true }), 800);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Não foi possível alterar a senha.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 px-4">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-lg">
        <div className="mb-6 flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-amber-100 text-amber-700">
            <KeyRound className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-slate-900">
              {obrigatoria ? 'Primeiro Acesso — Defina sua Senha' : 'Alterar Senha'}
            </h1>
            <p className="text-xs text-slate-500">{usuario?.email}</p>
          </div>
        </div>

        {obrigatoria && (
          <AlertBanner variant="warning" className="mb-5 text-xs">
            Por segurança, substitua a senha temporária antes de acessar o painel de telemetria.
          </AlertBanner>
        )}

        {error && (
          <AlertBanner variant="error" className="mb-4">
            {error}
          </AlertBanner>
        )}

        {success && (
          <AlertBanner variant="success" className="mb-4">
            Senha atualizada com sucesso! Redirecionando...
          </AlertBanner>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <FormInput
            id="senhaAtual"
            label="Senha Atual"
            type="password"
            required
            autoComplete="current-password"
            value={senhaAtual}
            onChange={(e) => setSenhaAtual(e.target.value)}
          />

          <FormInput
            id="novaSenha"
            label="Nova Senha (mínimo 8 caracteres)"
            type="password"
            required
            minLength={8}
            autoComplete="new-password"
            value={novaSenha}
            onChange={(e) => setNovaSenha(e.target.value)}
          />

          <FormInput
            id="confirmarSenha"
            label="Confirmar Nova Senha"
            type="password"
            required
            minLength={8}
            autoComplete="new-password"
            value={confirmarSenha}
            onChange={(e) => setConfirmarSenha(e.target.value)}
          />

          <Button
            type="submit"
            fullWidth
            disabled={success}
            isLoading={submitting}
            loadingText="Salvando..."
          >
            Atualizar Senha e Continuar
          </Button>
        </form>

        <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4 text-xs">
          {!obrigatoria ? (
            <button
              type="button"
              onClick={() => navigate('/')}
              className="font-medium text-slate-600 hover:text-slate-900"
            >
              ← Voltar ao Dashboard
            </button>
          ) : (
            <span />
          )}

          <button
            type="button"
            onClick={logout}
            className="inline-flex items-center gap-1 font-medium text-rose-600 hover:text-rose-700"
          >
            <LogOut className="h-3.5 w-3.5" />
            Sair da conta
          </button>
        </div>
      </div>
    </div>
  );
}
