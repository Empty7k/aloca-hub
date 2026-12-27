import { useState, useRef, useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import { Search, Menu, LogOut, ChevronDown, Sun, Moon, Monitor } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { useTheme, type ThemePreference } from '../../context/ThemeContext'
import { PERFIL_LABELS } from '../../lib/format'
import { Avatar } from '../ui/Avatar'
import { Badge } from '../ui/Badge'

const ROUTE_TITLES: Record<string, string> = {
  '/': 'Dashboard',
  '/assistente': 'Assistente IA',
  '/profissionais': 'Profissionais',
  '/clientes': 'Clientes',
  '/alocacoes': 'Alocações',
  '/vagas': 'Vagas & Matching',
  '/candidatos': 'Candidatos',
  '/candidaturas': 'Candidaturas',
  '/catalogos': 'Catálogos & CSV',
  '/usuarios': 'Usuários e permissões',
  '/auditoria': 'Auditoria LGPD',
}

const THEME_OPTIONS: Array<{ value: ThemePreference; label: string; icon: typeof Sun }> = [
  { value: 'light', label: 'Claro', icon: Sun },
  { value: 'dark', label: 'Escuro', icon: Moon },
  { value: 'system', label: 'Sistema', icon: Monitor },
]

interface TopbarProps {
  onOpenCommandPalette: () => void
  onOpenMobileMenu: () => void
}

export function Topbar({ onOpenCommandPalette, onOpenMobileMenu }: TopbarProps) {
  const { pathname } = useLocation()
  const { user, isPreviewMode, logout } = useAuth()
  const { theme, resolvedTheme, setTheme, toggleTheme } = useTheme()
  const [menuOpen, setMenuOpen] = useState(false)
  const menuRef = useRef<HTMLDivElement | null>(null)

  const pageTitle = ROUTE_TITLES[pathname] ?? 'AlocaHub'

  useEffect(() => {
    function handleOutsideClick(event: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setMenuOpen(false)
      }
    }
    if (menuOpen) {
      document.addEventListener('mousedown', handleOutsideClick)
    }
    return () => document.removeEventListener('mousedown', handleOutsideClick)
  }, [menuOpen])

  return (
    <header className="h-14 bg-surface border-b border-border-subtle px-4 lg:px-6 flex items-center justify-between gap-4 shrink-0 transition-colors duration-150">
      <div className="flex items-center gap-3 min-w-0">
        <button
          type="button"
          onClick={onOpenMobileMenu}
          className="lg:hidden inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-ink-secondary hover:bg-surface-subtle"
          aria-label="Abrir menu de navegação"
        >
          <Menu className="w-4 h-4" strokeWidth={1.75} />
        </button>
        <div className="flex items-center gap-2.5 min-w-0">
          <h1 className="text-[15px] font-semibold text-ink tracking-[-0.015em] truncate">
            {pageTitle}
          </h1>
          {isPreviewMode && (
            <Badge tone="partial" dot>
              Preview local
            </Badge>
          )}
        </div>
      </div>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onOpenCommandPalette}
          className="hidden sm:flex items-center gap-2 h-8 px-2.5 w-[220px] md:w-[260px] rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink-muted hover:border-border-strong hover:text-ink transition-colors"
        >
          <Search className="w-3.5 h-3.5 shrink-0" strokeWidth={1.75} />
          <span className="flex-1 text-left truncate">Buscar no sistema...</span>
          <kbd className="text-[11px] font-medium text-ink-muted bg-surface border border-border-subtle rounded-[4px] px-1.5 py-0.5 leading-none">
            Ctrl K
          </kbd>
        </button>

        <button
          type="button"
          onClick={onOpenCommandPalette}
          className="sm:hidden inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-ink-secondary hover:bg-surface-subtle"
          aria-label="Buscar"
        >
          <Search className="w-4 h-4" strokeWidth={1.75} />
        </button>

        <button
          type="button"
          onClick={toggleTheme}
          className="inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-ink-secondary hover:bg-surface-subtle hover:text-ink transition-colors"
          title={resolvedTheme === 'dark' ? 'Alternar para modo claro' : 'Alternar para modo noturno'}
          aria-label={resolvedTheme === 'dark' ? 'Alternar para modo claro' : 'Alternar para modo noturno'}
        >
          {resolvedTheme === 'dark' ? (
            <Sun className="w-4 h-4" strokeWidth={1.75} />
          ) : (
            <Moon className="w-4 h-4" strokeWidth={1.75} />
          )}
        </button>

        <div className="w-px h-5 bg-border-subtle mx-0.5" aria-hidden="true" />

        {user && (
          <div className="relative" ref={menuRef}>
            <button
              type="button"
              onClick={() => setMenuOpen((prev) => !prev)}
              className="flex items-center gap-2 h-8 pl-1 pr-2 rounded-[6px] hover:bg-canvas transition-colors"
              aria-expanded={menuOpen}
              aria-haspopup="menu"
            >
              <Avatar name={user.nome} size="sm" />
              <span className="hidden md:block text-[13px] font-medium text-ink max-w-[140px] truncate">
                {user.nome}
              </span>
              <ChevronDown className="w-3.5 h-3.5 text-ink-muted" strokeWidth={1.75} />
            </button>

            {menuOpen && (
              <div
                role="menu"
                style={{ boxShadow: 'var(--shadow-popover)' }}
                className="absolute right-0 mt-1.5 w-64 bg-surface border border-border-subtle rounded-[8px] py-1.5 z-40"
              >
                <div className="px-3 py-2 border-b border-border-subtle">
                  <p className="text-[13px] font-medium text-ink truncate">{user.nome}</p>
                  <p className="text-[12px] text-ink-muted truncate">{user.email}</p>
                  <div className="mt-1.5">
                    <Badge tone="active">{PERFIL_LABELS[user.perfil]}</Badge>
                  </div>
                </div>

                <div className="px-3 py-2.5 border-b border-border-subtle">
                  <p className="text-[11px] font-medium uppercase tracking-[0.06em] text-ink-subtle mb-2">
                    Aparência
                  </p>
                  <div
                    role="group"
                    aria-label="Selecionar tema"
                    className="grid grid-cols-3 gap-1 p-0.5 rounded-[6px] bg-canvas border border-border-subtle"
                  >
                    {THEME_OPTIONS.map((option) => {
                      const Icon = option.icon
                      const active = theme === option.value
                      return (
                        <button
                          key={option.value}
                          type="button"
                          onClick={() => setTheme(option.value)}
                          className={`flex items-center justify-center gap-1 h-7 rounded-[5px] text-[12px] font-medium transition-colors ${
                            active
                              ? 'bg-surface text-ink border border-border-subtle'
                              : 'text-ink-muted hover:text-ink border border-transparent'
                          }`}
                        >
                          <Icon className="w-3 h-3 shrink-0" strokeWidth={1.75} />
                          <span>{option.label}</span>
                        </button>
                      )
                    })}
                  </div>
                </div>

                <button
                  type="button"
                  role="menuitem"
                  onClick={() => {
                    setMenuOpen(false)
                    void logout()
                  }}
                  className="w-full flex items-center gap-2 px-3 py-2 text-[13px] text-state-conflict hover:bg-state-conflict-bg transition-colors"
                >
                  <LogOut className="w-3.5 h-3.5" strokeWidth={1.75} />
                  Encerrar sessão
                </button>
              </div>
            )}
          </div>
        )}
      </div>
    </header>
  )
}
