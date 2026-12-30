import { useState, type FormEvent } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import {
  AlertCircle,
  CheckCircle2,
  Eye,
  EyeOff,
  ShieldCheck,
  CalendarRange,
  BarChart3,
  Sun,
  Moon,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useTheme } from '../context/ThemeContext'
import { ApiError } from '../lib/api'
import { Button } from '../components/ui/Button'

export function LoginPage() {
  const { isAuthenticated, login, enterPreviewMode } = useAuth()
  const { resolvedTheme, toggleTheme } = useTheme()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<{ message: string; correlationId?: string } | null>(null)

  const from = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname ?? '/'

  if (isAuthenticated) {
    return <Navigate to={from} replace />
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)

    if (!email.trim() || !senha) {
      setError({ message: 'Informe seu e-mail corporativo e sua senha.' })
      return
    }

    setSubmitting(true)
    try {
      await login(email.trim(), senha)
    } catch (err) {
      if (err instanceof ApiError) {
        setError({ message: err.message, correlationId: err.correlationId })
      } else {
        setError({
          message: 'Não foi possível conectar à API. Verifique se o back-end está em execução.',
        })
      }
    } finally {
      setSubmitting(false)
    }
  }

  function fillDemoCredentials() {
    setEmail('admin@demo.alocahub.local')
    setSenha('Demo@AlocaHub2026!')
    setError(null)
  }

  return (
    <div className="min-h-screen grid lg:grid-cols-12 bg-canvas transition-colors duration-150">
      {/* Left: Auth form */}
      <div className="lg:col-span-6 flex flex-col justify-between px-6 sm:px-12 py-8">
        <div className="flex items-center justify-between gap-4">
          <div className="flex items-center gap-2.5">
            <div className="w-7 h-7 rounded-[6px] bg-brand flex items-center justify-center">
              <svg viewBox="0 0 24 24" className="w-4 h-4 fill-white" aria-hidden="true">
                <path d="M5.5 18.5L12 5.5l6.5 13h-3l-1.3-2.7H9.8l-1.3 2.7h-3zm5.4-5.2h2.2L12 10.9l-1.1 2.4z" />
              </svg>
            </div>
            <span className="text-[15px] font-semibold text-ink tracking-[-0.02em]">
              AlocaHub
            </span>
          </div>

          <button
            type="button"
            onClick={toggleTheme}
            className="inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-ink-secondary hover:bg-surface-subtle hover:text-ink border border-transparent hover:border-border-subtle transition-colors"
            title={resolvedTheme === 'dark' ? 'Alternar para modo claro' : 'Alternar para modo noturno'}
            aria-label={resolvedTheme === 'dark' ? 'Alternar para modo claro' : 'Alternar para modo noturno'}
          >
            {resolvedTheme === 'dark' ? (
              <Sun className="w-4 h-4" strokeWidth={1.75} />
            ) : (
              <Moon className="w-4 h-4" strokeWidth={1.75} />
            )}
          </button>
        </div>

        <div className="w-full max-w-[380px] mx-auto py-12">
          <h1 className="text-[22px] font-semibold text-ink tracking-[-0.025em]">
            Acesse sua conta
          </h1>
          <p className="text-[14px] text-ink-muted mt-1.5">
            Entre com suas credenciais corporativas para gerenciar talentos, projetos e alocações.
          </p>

          <form onSubmit={handleSubmit} className="mt-7 space-y-4" noValidate>
            <div>
              <label
                htmlFor="login-email"
                className="block text-[13px] font-medium text-ink mb-1.5"
              >
                E-mail corporativo
              </label>
              <input
                id="login-email"
                name="email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="nome@empresa.com.br"
                className="w-full h-9 px-3 rounded-[6px] bg-surface border border-border-subtle text-[14px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand focus:ring-2 focus:ring-brand/20 transition-colors"
              />
            </div>

            <div>
              <label
                htmlFor="login-password"
                className="block text-[13px] font-medium text-ink mb-1.5"
              >
                Senha
              </label>
              <div className="relative">
                <input
                  id="login-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={senha}
                  onChange={(e) => setSenha(e.target.value)}
                  placeholder="Digite sua senha"
                  className="w-full h-9 pl-3 pr-9 rounded-[6px] bg-surface border border-border-subtle text-[14px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand focus:ring-2 focus:ring-brand/20 transition-colors"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-ink-muted hover:text-ink"
                  aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'}
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            {error && (
              <div
                role="alert"
                className="flex items-start gap-2.5 p-3 rounded-[6px] bg-state-conflict-bg border border-state-conflict-border text-state-conflict"
              >
                <AlertCircle className="w-4 h-4 mt-0.5 shrink-0" strokeWidth={1.75} />
                <div className="text-[13px] leading-snug">
                  <p className="font-medium">{error.message}</p>
                  {error.correlationId && (
                    <p className="text-[11px] opacity-80 mt-1 tabular-nums">
                      ID de rastreio: {error.correlationId}
                    </p>
                  )}
                </div>
              </div>
            )}

            <Button type="submit" variant="primary" className="w-full h-9" disabled={submitting}>
              {submitting ? 'Autenticando...' : 'Entrar'}
            </Button>
          </form>

          {import.meta.env.DEV && (
            <div className="mt-6 pt-5 border-t border-border-subtle space-y-2.5">
              <p className="text-[11px] font-medium uppercase tracking-[0.06em] text-ink-subtle">
                Ambiente de desenvolvimento
              </p>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                <Button variant="secondary" size="sm" onClick={fillDemoCredentials}>
                  Preencher demo
                </Button>
                <Button variant="ghost" size="sm" onClick={enterPreviewMode}>
                  Preview visual offline
                </Button>
              </div>
            </div>
          )}
        </div>

        <p className="text-[12px] text-ink-subtle">
          AlocaHub · Plataforma corporativa de gestão e alocação de consultores
        </p>
      </div>

      {/* Right: Calm institutional panel */}
      <div className="hidden lg:flex lg:col-span-6 bg-panel-brand text-[#E8EDF3] flex-col justify-between p-12 border-l border-panel-brand-border transition-colors duration-150">
        <div className="flex items-center gap-2 text-[12px] text-[#C8D3E0]">
          <CheckCircle2 className="w-4 h-4 text-[#8BB3A8]" strokeWidth={1.75} />
          <span>Operação centralizada com trilha de auditoria LGPD</span>
        </div>

        <div className="max-w-[440px]">
          <p className="text-[12px] font-medium uppercase tracking-[0.08em] text-[#A8C8BF] mb-3">
            Enterprise Resource Allocation
          </p>
          <h2 className="text-[28px] font-semibold leading-[1.2] tracking-[-0.025em] text-white">
            Decisões de alocação baseadas em capacidade real e competência técnica.
          </h2>
          <p className="text-[14px] text-[#C8D3E0] mt-4 leading-relaxed">
            Acompanhe disponibilidade em tempo real, previna conflitos acima de 100% e conecte
            profissionais às vagas certas em um único ambiente.
          </p>

          <div className="mt-10 space-y-5 border-t border-white/12 pt-8">
            <div className="flex items-start gap-3.5">
              <div className="w-8 h-8 rounded-[6px] bg-white/8 border border-white/10 flex items-center justify-center shrink-0">
                <CalendarRange className="w-4 h-4 text-[#A8C8BF]" strokeWidth={1.75} />
              </div>
              <div>
                <p className="text-[13px] font-medium text-white">Validação temporal de capacidade</p>
                <p className="text-[12px] text-[#AAB7C7] mt-0.5">
                  Controle automático de sobreposição entre alocações ativas e planejadas.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3.5">
              <div className="w-8 h-8 rounded-[6px] bg-white/8 border border-white/10 flex items-center justify-center shrink-0">
                <BarChart3 className="w-4 h-4 text-[#A8C8BF]" strokeWidth={1.75} />
              </div>
              <div>
                <p className="text-[13px] font-medium text-white">Visibilidade executiva de bench</p>
                <p className="text-[12px] text-[#AAB7C7] mt-0.5">
                  Indicadores de ocupação, senioridade e alertas de encerramentos próximos.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3.5">
              <div className="w-8 h-8 rounded-[6px] bg-white/8 border border-white/10 flex items-center justify-center shrink-0">
                <ShieldCheck className="w-4 h-4 text-[#A8C8BF]" strokeWidth={1.75} />
              </div>
              <div>
                <p className="text-[13px] font-medium text-white">Controle de acesso granular (RBAC)</p>
                <p className="text-[12px] text-[#AAB7C7] mt-0.5">
                  Permissões separadas para administração, gestão, recrutamento e consulta.
                </p>
              </div>
            </div>
          </div>
        </div>

        <div className="flex items-center justify-between text-[12px] text-[#98A6B8] border-t border-white/12 pt-5">
          <span>Spring Boot 4 · PostgreSQL 18</span>
          <span className="tabular-nums">v1.1.0</span>
        </div>
      </div>
    </div>
  )
}
