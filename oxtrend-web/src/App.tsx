import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './contexts/AuthContext';
import { ProtectedRoute } from './components/layout/ProtectedRoute';
import { AppLayout } from './components/layout/AppLayout';
import { LoginPage } from './pages/LoginPage';
import { TrocarSenhaPage } from './pages/TrocarSenhaPage';
import { DashboardPage } from './pages/DashboardPage';
import { AlertasPage } from './pages/AlertasPage';
import { PontosPage } from './pages/PontosPage';
import { DispositivosPage } from './pages/DispositivosPage';
import { SetoresPage } from './pages/SetoresPage';
import { UsuariosPage } from './pages/UsuariosPage';
import { EmpresasPage } from './pages/EmpresasPage';

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          {/* Rota protegida fora do AppLayout para primeiro acesso obrigatório */}
          <Route element={<ProtectedRoute />}>
            <Route path="/trocar-senha" element={<TrocarSenhaPage />} />
          </Route>

          {/* Rotas autenticadas dentro do layout principal */}
          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route path="/" element={<DashboardPage />} />
              <Route path="/alertas" element={<AlertasPage />} />
              <Route path="/pontos" element={<PontosPage />} />

              <Route element={<ProtectedRoute allowedRoles={['SUPER_ADMIN', 'ADMIN_EMPRESA']} />}>
                <Route path="/dispositivos" element={<DispositivosPage />} />
                <Route path="/setores" element={<SetoresPage />} />
                <Route path="/usuarios" element={<UsuariosPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['SUPER_ADMIN']} />}>
                <Route path="/empresas" element={<EmpresasPage />} />
              </Route>
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
