import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './contexts/AuthContext';
import { ProtectedRoute } from './components/layout/ProtectedRoute';
import { AppLayout } from './components/layout/AppLayout';
import { LoginPage } from './pages/LoginPage';
import { TrocarSenhaPage } from './pages/TrocarSenhaPage';
import { ModulePlaceholderPage } from './pages/ModulePlaceholderPage';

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
              <Route
                path="/"
                element={
                  <ModulePlaceholderPage
                    title="Dashboard em Tempo Real"
                    description="Cards de pressão, nível %, status ONLINE/OFFLINE e gráfico histórico serão implementados na próxima branch."
                  />
                }
              />
              <Route
                path="/alertas"
                element={
                  <ModulePlaceholderPage
                    title="Painel de Incidentes e Alertas"
                    description="Gestão de alertas ALERTA/CRITICO e predições da IA."
                  />
                }
              />
              <Route
                path="/pontos"
                element={
                  <ModulePlaceholderPage
                    title="Pontos de Monitoramento & Trocas de Cilindro"
                    description="Cadastro de pontos monitorados e registro de substituição de cilindros."
                  />
                }
              />

              <Route element={<ProtectedRoute allowedRoles={['SUPER_ADMIN', 'ADMIN_EMPRESA']} />}>
                <Route
                  path="/dispositivos"
                  element={
                    <ModulePlaceholderPage
                      title="Dispositivos IoT (ESP32 / WT32-ETH01)"
                      description="Gestão de placas, MAC Address e vínculo 1:1 com pontos."
                    />
                  }
                />
                <Route
                  path="/setores"
                  element={
                    <ModulePlaceholderPage
                      title="Setores"
                      description="Cadastro de alas hospitalares e setores monitorados."
                    />
                  }
                />
                <Route
                  path="/usuarios"
                  element={
                    <ModulePlaceholderPage
                      title="Usuários e Permissões"
                      description="Gestão de operadores, gestores e assinantes de alertas."
                    />
                  }
                />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['SUPER_ADMIN']} />}>
                <Route
                  path="/empresas"
                  element={
                    <ModulePlaceholderPage
                      title="Empresas (Tenants)"
                      description="Gestão global de hospitais, indústrias e laboratórios clientes."
                    />
                  }
                />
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
