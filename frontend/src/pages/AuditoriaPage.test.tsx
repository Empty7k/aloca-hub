import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AuditoriaPage } from './AuditoriaPage'

const mockApiRequest = vi.fn()

vi.mock('../lib/api', async () => {
  const actual = await vi.importActual<typeof import('../lib/api')>('../lib/api')
  return { ...actual, apiRequest: (...args: unknown[]) => mockApiRequest(...args) }
})

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'admin-1', nome: 'Admin', email: 'admin@alocahub.local', perfil: 'ADMIN', ativo: true },
    isAuthenticated: true,
    isLoading: false,
    isPreviewMode: false,
    hasRole: (...roles: string[]) => roles.includes('ADMIN'),
  }),
}))

describe('AuditoriaPage', () => {
  beforeEach(() => {
    mockApiRequest.mockReset()
    mockApiRequest.mockImplementation((path: string) => {
      if (path.startsWith('/auth/usuarios')) {
        return Promise.resolve({
          content: [{ id: 'admin-1', nome: 'Admin', email: 'admin@alocahub.local', perfil: 'ADMIN', ativo: true }],
          page: { size: 100, number: 0, totalElements: 1, totalPages: 1 },
        })
      }
      return Promise.resolve({
        content: [
          {
            id: 'ev-1',
            usuarioId: 'admin-1',
            acao: 'CONSULTAR_IA',
            recurso: 'AI_RAG',
            recursoId: null,
            detalhe: 'Consulta RAG fundamentada',
            ipOrigem: '127.0.0.1',
            dataEvento: '2026-12-29T10:00:00',
          },
          {
            id: 'ev-2',
            usuarioId: 'admin-1',
            acao: 'EXECUTAR_FERRAMENTA_IA',
            recurso: 'AI_TOOL',
            recursoId: 'simularAlocacao',
            detalhe: 'Simulação concluída',
            ipOrigem: '127.0.0.1',
            dataEvento: '2026-12-29T09:58:00',
          },
        ],
        page: { size: 20, number: 0, totalElements: 2, totalPages: 1 },
      })
    })
  })

  it('exibe eventos de IA e filtra por ação', async () => {
    const user = userEvent.setup()
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })

    render(
      <QueryClientProvider client={queryClient}>
        <AuditoriaPage />
      </QueryClientProvider>,
    )

    await waitFor(() => {
      expect(screen.getByText('Consulta RAG fundamentada')).toBeInTheDocument()
      expect(screen.getByText('Simulação concluída')).toBeInTheDocument()
    })

    await user.selectOptions(screen.getByLabelText('Filtrar por ação'), 'CONSULTAR_IA')
    await waitFor(() => {
      expect(mockApiRequest).toHaveBeenCalledWith(expect.stringContaining('acao=CONSULTAR_IA'))
    })
  })
})
