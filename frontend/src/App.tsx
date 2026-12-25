import type { ReactNode } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AuthProvider, useAuth } from './context/AuthContext'
import { ThemeProvider } from './context/ThemeContext'
import { ToastProvider } from './components/ui/ToastProvider'
import { AppShell } from './components/layout/AppShell'
import { LoginPage } from './pages/LoginPage'
import { DashboardPage } from './pages/DashboardPage'
import { ModulePlaceholderPage } from './pages/ModulePlaceholderPage'
import type { PerfilUsuario } from './types/api'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
})

function ProtectedRoute({
  children,
  roles,
}: {
  children: ReactNode
  roles?: PerfilUsuario[]
}) {
  const { isAuthenticated, isLoading, hasRole } = useAuth()
  const location = useLocation()

  if (isLoading) {
    return (
      <div className="h-screen flex items-center justify-center bg-canvas">
        <div className="flex flex-col items-center gap-3">
          <div className="w-7 h-7 rounded-[6px] bg-brand animate-pulse" />
          <p className="text-[13px] text-ink-muted">Carregando AlocaHub...</p>
        </div>
      </div>
    )
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  if (roles && !hasRole(...roles)) {
    return <Navigate to="/" replace />
  }

  return <>{children}</>
}

export function App() {
  return (
    <ThemeProvider>
      <QueryClientProvider client={queryClient}>
        <ToastProvider>
          <AuthProvider>
            <BrowserRouter>
              <Routes>
                <Route path="/login" element={<LoginPage />} />
                <Route
                  element={
                    <ProtectedRoute>
                      <AppShell />
                    </ProtectedRoute>
                  }
                >
                  <Route index element={<DashboardPage />} />
                  <Route
                    path="/profissionais"
                    element={
                      <ModulePlaceholderPage
                        title="Profissionais"
                        phase="10B"
                        description="Tabela filtrável por senioridade, cargo, trilha e tecnologia, com ocupação atual e painel lateral de detalhes."
                      />
                    }
                  />
                  <Route
                    path="/clientes"
                    element={
                      <ModulePlaceholderPage
                        title="Clientes"
                        phase="10B"
                        description="Gestão de empresas clientes com validação real de CNPJ, status e projetos associados."
                      />
                    }
                  />
                  <Route
                    path="/alocacoes"
                    element={
                      <ModulePlaceholderPage
                        title="Alocações"
                        phase="10B"
                        description="Tabela e timeline horizontal de ocupação com validação temporal de capacidade ≤ 100%."
                      />
                    }
                  />
                  <Route
                    path="/vagas"
                    element={
                      <ModulePlaceholderPage
                        title="Vagas & Matching"
                        phase="10C"
                        description="Gestão de posições em aberto com ranking técnico de compatibilidade (score 0–100)."
                      />
                    }
                  />
                  <Route
                    path="/candidatos"
                    element={
                      <ModulePlaceholderPage
                        title="Candidatos"
                        phase="10C"
                        description="Banco de talentos com filtros por status, trilha e competências técnicas."
                      />
                    }
                  />
                  <Route
                    path="/candidaturas"
                    element={
                      <ModulePlaceholderPage
                        title="Candidaturas"
                        phase="10C"
                        description="Acompanhamento de etapas do processo seletivo sincronizado com o status do candidato."
                      />
                    }
                  />
                  <Route
                    path="/catalogos"
                    element={
                      <ModulePlaceholderPage
                        title="Catálogos & CSV"
                        phase="10C"
                        description="Manutenção de cargos, cursos, instituições, linguagens, trilhas e importação CSV assíncrona."
                      />
                    }
                  />
                  <Route
                    path="/usuarios"
                    element={
                      <ProtectedRoute roles={['ADMIN']}>
                        <ModulePlaceholderPage
                          title="Usuários e permissões"
                          phase="10C"
                          description="Administração de contas e perfis RBAC (ADMIN, GESTOR, RECRUTADOR e VISUALIZADOR)."
                        />
                      </ProtectedRoute>
                    }
                  />
                  <Route
                    path="/auditoria"
                    element={
                      <ProtectedRoute roles={['ADMIN']}>
                        <ModulePlaceholderPage
                          title="Auditoria LGPD"
                          phase="10C"
                          description="Consulta filtrável à trilha imutável de eventos de acesso e alteração."
                        />
                      </ProtectedRoute>
                    }
                  />
                </Route>
                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </BrowserRouter>
          </AuthProvider>
        </ToastProvider>
      </QueryClientProvider>
    </ThemeProvider>
  )
}

export default App
