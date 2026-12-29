import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { CandidaturasPage } from './CandidaturasPage'
import { ToastProvider } from '../components/ui/ToastProvider'

const mockApiRequest = vi.fn()

vi.mock('../lib/api', async () => {
  const actual = await vi.importActual<typeof import('../lib/api')>('../lib/api')
  return { ...actual, apiRequest: (...args: unknown[]) => mockApiRequest(...args) }
})

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'u-1', nome: 'Recrutador', email: 'rec@alocahub.local', perfil: 'RECRUTADOR', ativo: true },
    isAuthenticated: true,
    isLoading: false,
    isPreviewMode: false,
    hasRole: (...roles: string[]) => roles.includes('RECRUTADOR'),
  }),
}))

describe('CandidaturasPage', () => {
  beforeEach(() => {
    mockApiRequest.mockReset()
    mockApiRequest.mockImplementation((path: string) => {
      if (path.startsWith('/vagas')) {
        return Promise.resolve({
          content: [{ id: 'v-1', titulo: 'Dev Java Sênior' }],
          page: { size: 100, number: 0, totalElements: 1, totalPages: 1 },
        })
      }
      if (path.startsWith('/candidatos')) {
        return Promise.resolve({
          content: [{ id: 'c-1', nome: 'Camila Freitas' }],
          page: { size: 100, number: 0, totalElements: 1, totalPages: 1 },
        })
      }
      if (path.startsWith('/candidaturas/') && path.endsWith('/etapa')) {
        return Promise.resolve({
          id: 'cand-1',
          vagaId: 'v-1',
          candidatoId: 'c-1',
          etapa: 'APROVADO',
          observacoes: 'Excelente entrevista',
          dataCandidatura: '2026-12-20T10:00:00',
        })
      }
      return Promise.resolve({
        content: [
          {
            id: 'cand-1',
            vagaId: 'v-1',
            candidatoId: 'c-1',
            etapa: 'PROPOSTA',
            observacoes: 'Aguardando resposta',
            dataCandidatura: '2026-12-20T10:00:00',
          },
        ],
        page: { size: 10, number: 0, totalElements: 1, totalPages: 1 },
      })
    })
  })

  it('lista candidaturas e atualiza etapa via modal (PATCH /candidaturas/{id}/etapa)', async () => {
    const user = userEvent.setup()
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })

    render(
      <QueryClientProvider client={queryClient}>
        <ToastProvider>
          <CandidaturasPage />
        </ToastProvider>
      </QueryClientProvider>,
    )

    await waitFor(() => {
      expect(screen.getByRole('cell', { name: 'Camila Freitas' })).toBeInTheDocument()
      expect(screen.getByRole('cell', { name: 'Dev Java Sênior' })).toBeInTheDocument()
    })

    await user.click(screen.getByRole('button', { name: 'Etapa' }))
    await user.selectOptions(screen.getByLabelText('Nova etapa'), 'APROVADO')
    await user.click(screen.getByRole('button', { name: 'Salvar etapa' }))

    await waitFor(() => {
      expect(mockApiRequest).toHaveBeenCalledWith(
        '/candidaturas/cand-1/etapa',
        expect.objectContaining({
          method: 'PATCH',
          body: expect.objectContaining({ etapa: 'APROVADO' }),
        }),
      )
    })
  })
})
