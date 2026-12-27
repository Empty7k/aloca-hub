import { NavLink } from 'react-router-dom'
import {
  LayoutDashboard,
  MessageSquareText,
  Users,
  Building2,
  CalendarRange,
  Briefcase,
  UserPlus,
  GitBranch,
  Database,
  ShieldCheck,
  FileSearch,
  PanelLeftClose,
  PanelLeftOpen,
  type LucideIcon,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import type { PerfilUsuario } from '../../types/api'

interface NavItem {
  label: string
  to: string
  icon: LucideIcon
  roles?: PerfilUsuario[]
}

interface NavGroup {
  title: string
  items: NavItem[]
}

const NAV_GROUPS: NavGroup[] = [
  {
    title: 'Visão geral',
    items: [
      { label: 'Dashboard', to: '/', icon: LayoutDashboard },
      { label: 'Assistente IA', to: '/assistente', icon: MessageSquareText },
    ],
  },
  {
    title: 'Operação',
    items: [
      { label: 'Profissionais', to: '/profissionais', icon: Users },
      { label: 'Clientes', to: '/clientes', icon: Building2 },
      { label: 'Alocações', to: '/alocacoes', icon: CalendarRange },
    ],
  },
  {
    title: 'Recrutamento',
    items: [
      { label: 'Vagas & Matching', to: '/vagas', icon: Briefcase },
      { label: 'Candidatos', to: '/candidatos', icon: UserPlus, roles: ['ADMIN', 'GESTOR', 'RECRUTADOR'] },
      { label: 'Candidaturas', to: '/candidaturas', icon: GitBranch, roles: ['ADMIN', 'GESTOR', 'RECRUTADOR'] },
    ],
  },
  {
    title: 'Sistema',
    items: [
      { label: 'Catálogos & CSV', to: '/catalogos', icon: Database },
      { label: 'Usuários e permissões', to: '/usuarios', icon: ShieldCheck, roles: ['ADMIN'] },
      { label: 'Auditoria LGPD', to: '/auditoria', icon: FileSearch, roles: ['ADMIN'] },
    ],
  },
]

interface SidebarProps {
  collapsed: boolean
  onToggleCollapse: () => void
  onNavigate?: () => void
}

export function Sidebar({ collapsed, onToggleCollapse, onNavigate }: SidebarProps) {
  const { hasRole } = useAuth()

  return (
    <aside
      className={`flex flex-col h-full bg-surface border-r border-border-subtle transition-[width,background-color,border-color] duration-200 shrink-0 ${
        collapsed ? 'w-[68px]' : 'w-[244px]'
      }`}
      aria-label="Navegação principal"
    >
      {/* Brand header */}
      <div className="flex items-center justify-between h-14 px-3.5 border-b border-border-subtle shrink-0">
        <div className={`flex items-center gap-2.5 min-w-0 ${collapsed ? 'mx-auto' : ''}`}>
          <div className="w-7 h-7 rounded-[6px] bg-brand flex items-center justify-center shrink-0">
            <svg viewBox="0 0 24 24" className="w-4 h-4 fill-white" aria-hidden="true">
              <path d="M5.5 18.5L12 5.5l6.5 13h-3l-1.3-2.7H9.8l-1.3 2.7h-3zm5.4-5.2h2.2L12 10.9l-1.1 2.4z" />
            </svg>
          </div>
          {!collapsed && (
            <div className="min-w-0">
              <p className="text-[14px] font-semibold text-ink tracking-[-0.02em] leading-none">
                AlocaHub
              </p>
              <p className="text-[11px] text-ink-muted mt-0.5 leading-none">Gestão de Alocação</p>
            </div>
          )}
        </div>
        {!collapsed && (
          <button
            type="button"
            onClick={onToggleCollapse}
            className="hidden lg:inline-flex items-center justify-center w-7 h-7 rounded-[6px] text-ink-muted hover:bg-surface-subtle hover:text-ink transition-colors"
            title="Recolher menu lateral"
            aria-label="Recolher menu lateral"
          >
            <PanelLeftClose className="w-4 h-4" strokeWidth={1.75} />
          </button>
        )}
      </div>

      {/* Navigation groups */}
      <nav className="flex-1 overflow-y-auto px-2.5 py-4 space-y-5">
        {NAV_GROUPS.map((group) => {
          const visibleItems = group.items.filter(
            (item) => !item.roles || hasRole(...item.roles),
          )
          if (visibleItems.length === 0) return null

          return (
            <div key={group.title}>
              {!collapsed && (
                <p className="px-2.5 mb-1.5 text-[11px] font-medium uppercase tracking-[0.06em] text-ink-subtle">
                  {group.title}
                </p>
              )}
              <ul className="space-y-0.5">
                {visibleItems.map((item) => {
                  const Icon = item.icon
                  return (
                    <li key={item.to}>
                      <NavLink
                        to={item.to}
                        end={item.to === '/'}
                        onClick={onNavigate}
                        title={collapsed ? item.label : undefined}
                        className={({ isActive }) =>
                          `flex items-center gap-2.5 h-8 rounded-[6px] text-[13px] transition-colors duration-150 ${
                            collapsed ? 'justify-center px-0' : 'px-2.5'
                          } ${
                            isActive
                              ? 'bg-brand-soft text-ink font-medium'
                              : 'text-ink-secondary font-normal hover:bg-canvas hover:text-ink'
                          }`
                        }
                      >
                        {({ isActive }) => (
                          <>
                            <Icon
                              className={`w-4 h-4 shrink-0 ${
                                isActive ? 'text-brand' : 'text-ink-muted'
                              }`}
                              strokeWidth={1.75}
                            />
                            {!collapsed && <span className="truncate">{item.label}</span>}
                          </>
                        )}
                      </NavLink>
                    </li>
                  )
                })}
              </ul>
            </div>
          )
        })}
      </nav>

      {/* Expand control when collapsed */}
      {collapsed && (
        <div className="hidden lg:flex items-center justify-center p-2.5 border-t border-border-subtle">
          <button
            type="button"
            onClick={onToggleCollapse}
            className="inline-flex items-center justify-center w-8 h-8 rounded-[6px] text-ink-muted hover:bg-surface-subtle hover:text-ink transition-colors"
            title="Expandir menu lateral"
            aria-label="Expandir menu lateral"
          >
            <PanelLeftOpen className="w-4 h-4" strokeWidth={1.75} />
          </button>
        </div>
      )}
    </aside>
  )
}
