import { useState } from 'react';
import type { FormEvent } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { Lock, Mail, Wind } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { getApiErrorMessage } from '../services/api';
import { AlertBanner } from '../components/ui/AlertBanner';
import { Button } from '../components/ui/Button';
import { FormInput } from '../components/ui/FormInput';

export function LoginPage() {
  const { isAuthenticated, usuario, login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated && usuario) {
    return <Navigate to={usuario.precisaTrocarSenha ? '/trocar-senha' : '/'} replace />;
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);

    try {
      const user = await login({ email: email.trim(), senha });
      navigate(user.precisaTrocarSenha ? '/trocar-senha' : '/', { replace: true });
    } catch (err) {
      setError(getApiErrorMessage(err, 'E-mail ou senha inválidos.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-slate-900 via-slate-800 to-sky-950 px-4">
      <div className="w-full max-w-md rounded-2xl border border-slate-700/60 bg-white p-8 shadow-2xl">
        <div className="mb-8 flex flex-col items-center text-center">
          <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-sky-600 text-white shadow-md">
            <Wind className="h-6 w-6" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">OxTrend</h1>
          <p className="mt-1 text-sm text-slate-500">
            Monitoramento Inteligente de Gases sob Pressão
          </p>
        </div>

        {error && (
          <AlertBanner variant="error" className="mb-5">
            {error}
          </AlertBanner>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <FormInput
            id="email"
            label="E-mail"
            type="email"
            required
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="voce@hospital.com.br"
            leftIcon={<Mail className="h-4 w-4" />}
          />

          <FormInput
            id="senha"
            label="Senha"
            type="password"
            required
            autoComplete="current-password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            placeholder="••••••••"
            leftIcon={<Lock className="h-4 w-4" />}
          />

          <Button
            type="submit"
            fullWidth
            isLoading={submitting}
            loadingText="Entrando..."
            className="mt-2"
          >
            Entrar na Plataforma
          </Button>
        </form>

        <p className="mt-6 text-center text-xs text-slate-400">
          PIBITI / PIBIC 2026 — IFCE
        </p>
      </div>
    </div>
  );
}
