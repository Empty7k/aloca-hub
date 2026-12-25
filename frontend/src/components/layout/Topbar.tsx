import { useState, useRef, useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import { Search, Menu, LogOut, ChevronDown } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { PERFIL_LABELS } from '../../lib/format'
import { Avatar } from '../ui/Avatar'
import { Badge } from '../ui/Badge'

const ROUTE_TITLES: Record<string, string> = {
  '/': 'Dashboard',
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

interface TopbarProps {
  onOpenCommandPalette: () => void
  onOpenMobileMenu: () => void
}

export function Topbar({ onOpenCommandPalette, onOpenMobileMenu }: TopbarProps) {
  const { pathname } = useLocation()
  const { user, isPreviewMode, logout } = useAuth()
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
    <header className="h-14 bg-white border-b border-[#E8EBEF] px-4 lg:px-6 flex items-center justify-between gap-4 shrink-0">
      <div className="flex items-center gap-3 min-w-0">
        <button
          type="button"
          onClick={onOpenMobileMenu}
          className="lg:hidden inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-[#525D6D] hover:bg-[#F2F4F7]"
          aria-label="Abrir menu de navegação"
        >
          <Menu className="w-4 h-4" strokeWidth={1.75} />
        </button>
        <div className="flex items-center gap-2.5 min-w-0">
          <h1 className="text-[15px] font-semibold text-[#17202D] tracking-[-0.015em] truncate">
            {pageTitle}
          </h1>
          {isPreviewMode && (
            <Badge tone="partial" dot>
              Preview local
            </Badge>
          )}
        </div>
      </div>

      <div className="flex items-center gap-2.5">
        <button
          type="button"
          onClick={onOpenCommandPalette}
          className="hidden sm:flex items-center gap-2 h-8 px-2.5 w-[220px] md:w-[260px] rounded-[6px] bg-[#F7F8FA] border border-[#E8EBEF] text-[13px] text-[#778190] hover:border-[#D5DBE2] hover:text-[#17202D] transition-colors"
        >
          <Search className="w-3.5 h-3.5 shrink-0" strokeWidth={1.75} />
          <span className="flex-1 text-left truncate">Buscar no sistema...</span>
          <kbd className="text-[11px] font-medium text-[#778190] bg-white border border-[#E8EBEF] rounded-[4px] px-1.5 py-0.5 leading-none">
            Ctrl K
          </kbd>
        </button>

        <button
          type="button"
          onClick={onOpenCommandPalette}
          className="sm:hidden inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-[#525D6D] hover:bg-[#F2F4F7]"
          aria-label="Buscar"
        >
          <Search className="w-4 h-4" strokeWidth={1.75} />
        </button>

        <div className="w-px h-5 bg-[#E8EBEF]" aria-hidden="true" />

        {user && (
          <div className="relative" ref={menuRef}>
            <button
              type="button"
              onClick={() => setMenuOpen((prev) => !prev)}
              className="flex items-center gap-2 h-8 pl-1 pr-2 rounded-[6px] hover:bg-[#F7F8FA] transition-colors"
              aria-expanded={menuOpen}
              aria-haspopup="menu"
            >
              <Avatar name={user.nome} size="sm" />
              <span className="hidden md:block text-[13px] font-medium text-[#17202D] max-w-[140px] truncate">
                {user.nome}
              </span>
              <ChevronDown className="w-3.5 h-3.5 text-[#778190]" strokeWidth={1.75} />
            </button>

            {menuOpen && (
              <div
                role="menu"
                className="absolute right-0 mt-1.5 w-60 bg-white border border-[#E8EBEF] rounded-[8px] shadow-[0_6px_18px_rgba(23,32,45,0.08)] py-1.5 z-40"
              >
                <div className="px-3 py-2 border-b border-[#E8EBEF]">
                  <p className="text-[13px] font-medium text-[#17202D] truncate">{user.nome}</p>
                  <p className="text-[12px] text-[#778190] truncate">{user.email}</p>
                  <div className="mt-1.5">
                    <Badge tone="active">{PERFIL_LABELS[user.perfil]}</Badge>
                  </div>
                </div>
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => {
                    setMenuOpen(false)
                    void logout()
                  }}
                  className="w-full flex items-center gap-2 px-3 py-2 text-[13px] text-[#B42318] hover:bg-[#FEF2F2] transition-colors"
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
