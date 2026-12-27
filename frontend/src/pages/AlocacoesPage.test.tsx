import { describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AlocacoesPage } from './AlocacoesPage'
import { ToastProvider } from '../components/ui/ToastProvider'

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: {
      id: 'u-viewer',
      nome: 'Viewer',
      email: 'viewer@alocahub.local',
      perfil: 'VISUALIZADOR',
      ativo: true,
    },
    isAuthenticated: true,
    isLoading: false,
    isPreviewMode: true,
    hasRole: (...roles: string[]) => roles.includes('VISUALIZADOR'),
  }),
}))

describe('AlocacoesPage', () => {
  it('restringe ações de escrita para VISUALIZADOR e alterna entre tabela e timeline', async () => {
    const user = userEvent.setup()
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })

    render(
      <QueryClientProvider client={queryClient}>
        <ToastProvider>
          <AlocacoesPage />
        </ToastProvider>
      </QueryClientProvider>,
    )

    await waitFor(() => {
      expect(screen.getByText('Plataforma de Onboarding')).toBeInTheDocument()
    })

    // VISUALIZADOR não deve ver criação nem ações de mutação
    expect(screen.queryByRole('button', { name: /Nova alocação/i })).not.toBeInTheDocument()
    expect(screen.queryByTitle('Encerrar alocação')).not.toBeInTheDocument()
    expect(screen.queryByTitle('Excluir alocação')).not.toBeInTheDocument()

    // Alterna para timeline sem erros
    await user.click(screen.getByRole('button', { name: 'Timeline' }))
    expect(screen.getByText(/Plataforma de Onboarding · 100%/)).toBeInTheDocument()
  })
})
