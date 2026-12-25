import type { LoginResponse, ProblemDetail } from '../types/api'

const STORAGE_ACCESS = 'alocahub.accessToken'
const STORAGE_REFRESH = 'alocahub.refreshToken'

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? '/api'

export class ApiError extends Error {
  readonly status: number
  readonly problem?: ProblemDetail
  readonly correlationId?: string

  constructor(status: number, message: string, problem?: ProblemDetail, correlationId?: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
    this.correlationId = correlationId ?? problem?.correlationId
  }
}

export const tokenStorage = {
  getAccess(): string | null {
    return window.localStorage.getItem(STORAGE_ACCESS)
  },
  getRefresh(): string | null {
    return window.localStorage.getItem(STORAGE_REFRESH)
  },
  set(accessToken: string, refreshToken: string) {
    window.localStorage.setItem(STORAGE_ACCESS, accessToken)
    window.localStorage.setItem(STORAGE_REFRESH, refreshToken)
  },
  clear() {
    window.localStorage.removeItem(STORAGE_ACCESS)
    window.localStorage.removeItem(STORAGE_REFRESH)
  },
}

let inFlightRefresh: Promise<string | null> | null = null
let onUnauthorizedCallback: (() => void) | null = null

export function setUnauthorizedHandler(handler: (() => void) | null) {
  onUnauthorizedCallback = handler
}

function generateCorrelationId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `web-${Date.now()}-${Math.random().toString(16).slice(2, 10)}`
}

async function performRefresh(): Promise<string | null> {
  const refreshToken = tokenStorage.getRefresh()
  if (!refreshToken) return null

  try {
    const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Correlation-Id': generateCorrelationId(),
      },
      body: JSON.stringify({ refreshToken }),
    })

    if (!response.ok) {
      tokenStorage.clear()
      return null
    }

    const data = (await response.json()) as LoginResponse
    tokenStorage.set(data.accessToken, data.refreshToken)
    return data.accessToken
  } catch {
    return null
  }
}

async function refreshAccessTokenSingleFlight(): Promise<string | null> {
  if (!inFlightRefresh) {
    inFlightRefresh = performRefresh().finally(() => {
      inFlightRefresh = null
    })
  }
  return inFlightRefresh
}

export interface RequestOptions extends Omit<RequestInit, 'body'> {
  body?: unknown
  skipAuth?: boolean
  _retried?: boolean
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, skipAuth = false, _retried = false, headers: customHeaders, ...rest } = options
  const headers = new Headers(customHeaders)
  headers.set('X-Correlation-Id', headers.get('X-Correlation-Id') ?? generateCorrelationId())

  if (body !== undefined && !(body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }

  if (!skipAuth) {
    const accessToken = tokenStorage.getAccess()
    if (accessToken) {
      headers.set('Authorization', `Bearer ${accessToken}`)
    }
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...rest,
    headers,
    body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body),
  })

  if (response.status === 401 && !skipAuth && !_retried) {
    const nextToken = await refreshAccessTokenSingleFlight()
    if (nextToken) {
      return apiRequest<T>(path, { ...options, _retried: true })
    }
    tokenStorage.clear()
    onUnauthorizedCallback?.()
  }

  if (!response.ok) {
    const correlationId = response.headers.get('X-Correlation-Id') ?? undefined
    let problem: ProblemDetail | undefined
    const contentType = response.headers.get('Content-Type') ?? ''
    if (contentType.includes('json')) {
      try {
        problem = (await response.json()) as ProblemDetail
      } catch {
        problem = undefined
      }
    }
    const message =
      problem?.detail ?? problem?.title ?? `Erro ao processar requisição (HTTP ${response.status}).`
    throw new ApiError(response.status, message, problem, correlationId)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return (await response.json()) as T
}
