import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, apiRequest, setUnauthorizedHandler, tokenStorage } from './api'

describe('apiRequest & segurança JWT', () => {
  beforeEach(() => {
    window.localStorage.clear()
    setUnauthorizedHandler(null)
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('executa refresh single-flight para múltiplas requisições 401 simultâneas', async () => {
    tokenStorage.set('expired-access', 'valid-refresh')

    let refreshCount = 0
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input)
      const headers = new Headers(init?.headers)
      if (url.endsWith('/auth/refresh')) {
        refreshCount++
        await new Promise((r) => setTimeout(r, 20))
        return new Response(
          JSON.stringify({
            accessToken: 'new-access',
            refreshToken: 'new-refresh',
            tokenType: 'Bearer',
            expiresInSeconds: 3600,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        )
      }
      const auth = headers.get('Authorization')
      if (auth === 'Bearer expired-access') {
        return new Response(JSON.stringify({ detail: 'Token expirado' }), {
          status: 401,
          headers: { 'Content-Type': 'application/problem+json' },
        })
      }
      return new Response(JSON.stringify({ ok: true, url }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    })

    const [r1, r2] = await Promise.all([
      apiRequest<{ ok: boolean }>('/colaboradores'),
      apiRequest<{ ok: boolean }>('/empresas'),
    ])

    expect(r1.ok).toBe(true)
    expect(r2.ok).toBe(true)
    expect(refreshCount).toBe(1)
    expect(tokenStorage.getAccess()).toBe('new-access')
    expect(tokenStorage.getRefresh()).toBe('new-refresh')
    expect(fetchSpy).toHaveBeenCalled()
  })

  it('propaga X-Correlation-Id e converte ProblemDetail RFC 9457 em ApiError', async () => {
    tokenStorage.set('valid-access', 'valid-refresh')
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          title: 'Acesso negado',
          detail: 'Perfil sem permissão.',
          status: 403,
          correlationId: 'corr-123',
        }),
        {
          status: 403,
          headers: {
            'Content-Type': 'application/problem+json',
            'X-Correlation-Id': 'corr-123',
          },
        },
      ),
    )

    await expect(apiRequest('/candidatos')).rejects.toMatchObject({
      name: 'ApiError',
      status: 403,
      message: 'Perfil sem permissão.',
      correlationId: 'corr-123',
    } satisfies Partial<ApiError>)

    const sentHeaders = new Headers(fetchSpy.mock.calls[0][1]?.headers)
    expect(sentHeaders.get('X-Correlation-Id')).toBeTruthy()
  })

  it('limpa tokens e dispara onUnauthorized quando o refresh falha', async () => {
    tokenStorage.set('expired-access', 'revoked-refresh')
    const onUnauthorized = vi.fn()
    setUnauthorizedHandler(onUnauthorized)

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input)
      if (url.endsWith('/auth/refresh')) {
        return new Response(JSON.stringify({ detail: 'Refresh inválido' }), {
          status: 401,
          headers: { 'Content-Type': 'application/problem+json' },
        })
      }
      return new Response(JSON.stringify({ detail: 'Não autenticado' }), {
        status: 401,
        headers: { 'Content-Type': 'application/problem+json' },
      })
    })

    await expect(apiRequest('/colaboradores')).rejects.toBeInstanceOf(ApiError)
    expect(tokenStorage.getAccess()).toBeNull()
    expect(tokenStorage.getRefresh()).toBeNull()
    expect(onUnauthorized).toHaveBeenCalledTimes(1)
  })
})
