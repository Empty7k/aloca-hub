import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { UsuariosPage } from './UsuariosPage'
import { ToastProvider } from '../components/ui/ToastProvider'

const mockApiRequest = vi.fn()

vi.mock('../lib/api', async () => {
  const actual = await vi.importActual<typeof import('../lib/api')>('../lib/api')
  return { ...actual, apiRequest: (...args: unknown[]) => mockApiRequest(...args) }
})

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'admin-1', nome: 'Admin Principal', email: 'admin@alocahub.local', perfil: 'ADMIN', ativo: true },
    isAuthenticated: true,
    isLoading: false,
    isPreviewMode: false,
    hasRole: (...roles: string[]) => roles.includes('ADMIN'),
  }),
}))

describe('UsuariosPage', () => {
  beforeEach(() => {
    mockApiRequest.mockReset()
    mockApiRequest.mockImplementation((_path: string, opts?: { method?: string }) => {
      if (opts?.method === 'POST') {
        return Promise.resolve({
          id: 'usr-2',
          nome: 'Novo Gestor',
          email: 'gestor@alocahub.local',
          perfil: 'GESTOR',
          ativo: true,
        })
      }
      return Promise.resolve({
        content: [
          { id: 'admin-1', nome: 'Admin Principal', email: 'admin@alocahub.local', perfil: 'ADMIN', ativo: true },
          { id: 'usr-9', nome: 'Ana Gestora', email: 'ana@alocahub.local', perfil: 'GESTOR', ativo: true },
        ],
        page: { size: 10, number: 0, totalElements: 2, totalPages: 1 },
      })
    })
  })

  it('impede autoexclusão e cria novo usuário via POST /auth/usuarios', async () => {
    const user = userEvent.setup()
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })

    render(
      <QueryClientProvider client={queryClient}>
        <ToastProvider>
          <UsuariosPage />
        </ToastProvider>
      </QueryClientProvider>,
    )

    await waitFor(() => {
      expect(screen.getByText('Admin Principal')).toBeInTheDocument()
      expect(screen.getByText('Ana Gestora')).toBeInTheDocument()
    })

    // Próprio usuário tem botão de excluir desabilitado
    expect(screen.getByLabelText('Excluir Admin Principal')).toBeDisabled()
    expect(screen.getByLabelText('Excluir Ana Gestora')).not.toBeDisabled()

    await user.click(screen.getByRole('button', { name: 'Novo usuário' }))
    await user.type(screen.getByLabelText('Nome'), 'Novo Gestor')
    await user.type(screen.getByLabelText('E-mail'), 'gestor@alocahub.local')
    await user.type(screen.getByLabelText('Senha inicial (mín. 8)'), 'SenhaForte123!')
    await user.selectOptions(screen.getByLabelText('Perfil RBAC'), 'GESTOR')
    await user.click(screen.getByRole('button', { name: 'Criar usuário' }))

    await waitFor(() => {
      expect(mockApiRequest).toHaveBeenCalledWith(
        '/auth/usuarios',
        expect.objectContaining({
          method: 'POST',
          body: expect.objectContaining({ email: 'gestor@alocahub.local', perfil: 'GESTOR' }),
        }),
      )
    })
  })
})
