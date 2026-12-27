import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { apiRequest, setUnauthorizedHandler, tokenStorage } from '../lib/api'
import { PREVIEW_USER } from '../lib/demoPreviewData'
import type { LoginResponse, PerfilUsuario, UsuarioMe } from '../types/api'

const PREVIEW_STORAGE_KEY = 'alocahub.previewMode'

interface AuthContextValue {
  user: UsuarioMe | null
  isLoading: boolean
  isAuthenticated: boolean
  isPreviewMode: boolean
  login: (email: string, senha: string) => Promise<void>
  enterPreviewMode: () => void
  logout: () => Promise<void>
  hasRole: (...roles: PerfilUsuario[]) => boolean
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UsuarioMe | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isPreviewMode, setIsPreviewMode] = useState(false)

  const clearSession = useCallback(() => {
    tokenStorage.clear()
    window.sessionStorage.removeItem(PREVIEW_STORAGE_KEY)
    setIsPreviewMode(false)
    setUser(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(clearSession)
    return () => setUnauthorizedHandler(null)
  }, [clearSession])

  useEffect(() => {
    let active = true

    async function hydrate() {
      if (import.meta.env.DEV && window.sessionStorage.getItem(PREVIEW_STORAGE_KEY) === 'true') {
        if (active) {
          setIsPreviewMode(true)
          setUser(PREVIEW_USER)
          setIsLoading(false)
        }
        return
      }

      if (!tokenStorage.getAccess()) {
        if (active) setIsLoading(false)
        return
      }

      try {
        const me = await apiRequest<UsuarioMe>('/auth/me')
        if (active) setUser(me)
      } catch {
        if (active) clearSession()
      } finally {
        if (active) setIsLoading(false)
      }
    }

    void hydrate()
    return () => {
      active = false
    }
  }, [clearSession])

  const login = useCallback(async (email: string, senha: string) => {
    const tokens = await apiRequest<LoginResponse>('/auth/login', {
      method: 'POST',
      skipAuth: true,
      body: { email, senha },
    })
    tokenStorage.set(tokens.accessToken, tokens.refreshToken)
    window.sessionStorage.removeItem(PREVIEW_STORAGE_KEY)
    setIsPreviewMode(false)
    const me = await apiRequest<UsuarioMe>('/auth/me')
    setUser(me)
  }, [])

  const enterPreviewMode = useCallback(() => {
    if (!import.meta.env.DEV) return
    tokenStorage.clear()
    window.sessionStorage.setItem(PREVIEW_STORAGE_KEY, 'true')
    setIsPreviewMode(true)
    setUser(PREVIEW_USER)
  }, [])

  const logout = useCallback(async () => {
    const refreshToken = tokenStorage.getRefresh()
    if (!isPreviewMode && refreshToken) {
      try {
        await apiRequest<void>('/auth/logout', {
          method: 'POST',
          skipAuth: true,
          body: { refreshToken },
        })
      } catch {
        // Limpa sessão local mesmo se a API não responder
      }
    }
    clearSession()
  }, [clearSession, isPreviewMode])

  const hasRole = useCallback(
    (...roles: PerfilUsuario[]) => {
      if (!user) return false
      return roles.includes(user.perfil)
    },
    [user],
  )

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isLoading,
      isAuthenticated: user !== null,
      isPreviewMode,
      login,
      enterPreviewMode,
      logout,
      hasRole,
    }),
    [user, isLoading, isPreviewMode, login, enterPreviewMode, logout, hasRole],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
