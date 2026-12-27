import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AssistenteIaPage } from './AssistenteIaPage'
import { ToastProvider } from '../components/ui/ToastProvider'
import { ApiError } from '../lib/api'
import type { AiAskResponse } from '../types/api'

const mockApiRequest = vi.fn()
let currentRole = 'GESTOR'

vi.mock('../lib/api', async () => {
  const actual = await vi.importActual<typeof import('../lib/api')>('../lib/api')
  return {
    ...actual,
    apiRequest: (...args: unknown[]) => mockApiRequest(...args),
  }
})

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: {
      id: 'u-1',
      nome: 'Usuário Teste',
      email: 'teste@alocahub.local',
      perfil: currentRole,
      ativo: true,
    },
    isAuthenticated: true,
    isLoading: false,
    isPreviewMode: false,
    hasRole: (...roles: string[]) => roles.includes(currentRole),
  }),
}))

function renderPage() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <ToastProvider>
        <MemoryRouter>
          <AssistenteIaPage />
        </MemoryRouter>
      </ToastProvider>
    </QueryClientProvider>,
  )
}

describe('AssistenteIaPage', () => {
  beforeEach(() => {
    currentRole = 'GESTOR'
    mockApiRequest.mockReset()
    mockApiRequest.mockImplementation((path: string) => {
      if (path.startsWith('/colaboradores') || path.startsWith('/empresas')) {
        return Promise.resolve({
          content: [],
          page: { size: 100, number: 0, totalElements: 0, totalPages: 0 },
        })
      }
      return Promise.resolve({})
    })
  })

  it('envia pergunta para POST /api/ai/ask e exibe fontes e ferramentas acionadas', async () => {
    const user = userEvent.setup()
    const resposta: AiAskResponse = {
      resposta: 'Gabriel Martins Rocha possui experiência em Java 21 e está disponível.',
      fundamentada: true,
      fontes: [
        {
          documentId: 'doc-1',
          tipo: 'COLABORADOR',
          entidadeId: 'col-1',
          titulo: 'Gabriel Martins Rocha',
          score: 0.93,
          metadados: { senioridade: 'SENIOR', trilha: 'Backend' },
        },
      ],
      latenciaMs: 145,
      tokensEntrada: 120,
      tokensSaida: 40,
      tokensTotal: 160,
      ferramentasAcionadas: ['consultarDisponibilidadeColaborador'],
      simulacoes: [],
    }
    mockApiRequest.mockImplementation((path: string) => {
      if (path === '/api/ai/ask') return Promise.resolve(resposta)
      return Promise.resolve({
        content: [],
        page: { size: 100, number: 0, totalElements: 0, totalPages: 0 },
      })
    })

    renderPage()

    const textarea = screen.getByPlaceholderText(/Quem domina Java 21/i)
    await user.type(textarea, 'Quem domina Java 21?')
    await user.click(screen.getByRole('button', { name: 'Enviar' }))

    await waitFor(() => {
      expect(
        screen.getByText('Gabriel Martins Rocha possui experiência em Java 21 e está disponível.'),
      ).toBeInTheDocument()
    })
    expect(screen.getByText('Fundamentada na base')).toBeInTheDocument()
    expect(screen.getByText('consultarDisponibilidadeColaborador')).toBeInTheDocument()
    expect(screen.getByText('Fontes recuperadas (1)')).toBeInTheDocument()
    expect(screen.getByText(/145 ms · 160 tokens/)).toBeInTheDocument()
  })

  it('exibe selo de recusa segura quando fundamentada é falso', async () => {
    const user = userEvent.setup()
    mockApiRequest.mockImplementation((path: string) => {
      if (path === '/api/ai/ask') {
        return Promise.resolve({
          resposta: 'Não há dados suficientes na base do AlocaHub para responder com segurança.',
          fundamentada: false,
          fontes: [],
          latenciaMs: 80,
          tokensEntrada: 50,
          tokensSaida: 20,
          tokensTotal: 70,
          ferramentasAcionadas: [],
          simulacoes: [],
        } satisfies AiAskResponse)
      }
      return Promise.resolve({
        content: [],
        page: { size: 100, number: 0, totalElements: 0, totalPages: 0 },
      })
    })

    renderPage()

    const textarea = screen.getByPlaceholderText(/Quem domina Java 21/i)
    await user.type(textarea, 'Receita de bolo de cenoura')
    await user.click(screen.getByRole('button', { name: 'Enviar' }))

    await waitFor(() => {
      expect(screen.getByText('Sem evidências na base')).toBeInTheDocument()
    })
    expect(screen.getByText(/Não há dados suficientes/i)).toBeInTheDocument()
  })

  it('exibe mensagens claras para erros 403, 429 e 503', async () => {
    const user = userEvent.setup()
    mockApiRequest.mockImplementation((path: string) => {
      if (path === '/api/ai/ask') {
        return Promise.reject(new ApiError(429, 'Limite excedido'))
      }
      return Promise.resolve({
        content: [],
        page: { size: 100, number: 0, totalElements: 0, totalPages: 0 },
      })
    })

    renderPage()

    await user.type(screen.getByPlaceholderText(/Quem domina Java 21/i), 'Teste 429')
    await user.click(screen.getByRole('button', { name: 'Enviar' }))
    await waitFor(() => {
      expect(screen.getByText('Erro HTTP 429')).toBeInTheDocument()
      expect(screen.getByText(/limite máximo de chamadas de ferramentas/i)).toBeInTheDocument()
    })

    mockApiRequest.mockImplementation((path: string) => {
      if (path === '/api/ai/ask') {
        return Promise.reject(new ApiError(503, 'Indisponível'))
      }
      return Promise.resolve({
        content: [],
        page: { size: 100, number: 0, totalElements: 0, totalPages: 0 },
      })
    })
    await user.type(screen.getByPlaceholderText(/Quem domina Java 21/i), 'Teste 503')
    await user.click(screen.getByRole('button', { name: 'Enviar' }))
    await waitFor(() => {
      expect(screen.getByText('Erro HTTP 503')).toBeInTheDocument()
      expect(screen.getByText(/Provedor de IA indisponível/i)).toBeInTheDocument()
    })

    mockApiRequest.mockImplementation((path: string) => {
      if (path === '/api/ai/ask') {
        return Promise.reject(new ApiError(403, 'Sem permissão para candidatos'))
      }
      return Promise.resolve({
        content: [],
        page: { size: 100, number: 0, totalElements: 0, totalPages: 0 },
      })
    })
    await user.type(screen.getByPlaceholderText(/Quem domina Java 21/i), 'Teste 403')
    await user.click(screen.getByRole('button', { name: 'Enviar' }))
    await waitFor(() => {
      expect(screen.getByText('Erro HTTP 403')).toBeInTheDocument()
      expect(screen.getByText(/Sem permissão para candidatos/i)).toBeInTheDocument()
    })
  })

  it('restringe escopo de candidatos e simulador para VISUALIZADOR', () => {
    currentRole = 'VISUALIZADOR'
    renderPage()

    const scopeSelect = screen.getByLabelText('Escopo da busca')
    expect(scopeSelect).not.toHaveTextContent('Candidatos')
    expect(screen.queryByRole('button', { name: 'Reindexar base' })).not.toBeInTheDocument()
    expect(screen.getByText(/perfil atual é somente leitura/i)).toBeInTheDocument()
  })
})
