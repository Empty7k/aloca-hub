import type { ReactNode } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AuthProvider, useAuth } from './context/AuthContext'
import { ThemeProvider } from './context/ThemeContext'
import { ToastProvider } from './components/ui/ToastProvider'
import { AppShell } from './components/layout/AppShell'
import { LoginPage } from './pages/LoginPage'
import { DashboardPage } from './pages/DashboardPage'
import { AssistenteIaPage } from './pages/AssistenteIaPage'
import { ProfissionaisPage } from './pages/ProfissionaisPage'
import { ClientesPage } from './pages/ClientesPage'
import { AlocacoesPage } from './pages/AlocacoesPage'
import { VagasPage } from './pages/VagasPage'
import { CandidatosPage } from './pages/CandidatosPage'
import { CandidaturasPage } from './pages/CandidaturasPage'
import { CatalogosPage } from './pages/CatalogosPage'
import { UsuariosPage } from './pages/UsuariosPage'
import { AuditoriaPage } from './pages/AuditoriaPage'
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
                  <Route path="/assistente" element={<AssistenteIaPage />} />
                  <Route path="/profissionais" element={<ProfissionaisPage />} />
                  <Route path="/clientes" element={<ClientesPage />} />
                  <Route path="/alocacoes" element={<AlocacoesPage />} />
                  <Route path="/vagas" element={<VagasPage />} />
                  <Route
                    path="/candidatos"
                    element={
                      <ProtectedRoute roles={['ADMIN', 'GESTOR', 'RECRUTADOR']}>
                        <CandidatosPage />
                      </ProtectedRoute>
                    }
                  />
                  <Route
                    path="/candidaturas"
                    element={
                      <ProtectedRoute roles={['ADMIN', 'GESTOR', 'RECRUTADOR']}>
                        <CandidaturasPage />
                      </ProtectedRoute>
                    }
                  />
                  <Route path="/catalogos" element={<CatalogosPage />} />
                  <Route
                    path="/usuarios"
                    element={
                      <ProtectedRoute roles={['ADMIN']}>
                        <UsuariosPage />
                      </ProtectedRoute>
                    }
                  />
                  <Route
                    path="/auditoria"
                    element={
                      <ProtectedRoute roles={['ADMIN']}>
                        <AuditoriaPage />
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
