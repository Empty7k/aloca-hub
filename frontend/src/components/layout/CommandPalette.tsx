import { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Search,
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
  ArrowRight,
  type LucideIcon,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { apiRequest } from '../../lib/api'
import {
  PREVIEW_COLABORADORES,
  PREVIEW_EMPRESAS,
  PREVIEW_VAGAS,
} from '../../lib/demoPreviewData'
import type { Colaborador, Empresa, PagedModel, Vaga } from '../../types/api'

interface CommandItem {
  id: string
  group: string
  label: string
  meta?: string
  to: string
  icon: LucideIcon
}

interface CommandPaletteProps {
  open: boolean
  onClose: () => void
}

export function CommandPalette({ open, onClose }: CommandPaletteProps) {
  const navigate = useNavigate()
  const { hasRole, isPreviewMode } = useAuth()
  const [query, setQuery] = useState('')
  const [activeIndex, setActiveIndex] = useState(0)
  const [entityResults, setEntityResults] = useState<CommandItem[]>([])
  const [loadingEntities, setLoadingEntities] = useState(false)
  const inputRef = useRef<HTMLInputElement | null>(null)

  const navigationItems = useMemo<CommandItem[]>(() => {
    const base: CommandItem[] = [
      { id: 'nav-dashboard', group: 'Navegação', label: 'Dashboard', to: '/', icon: LayoutDashboard },
      { id: 'nav-assistente', group: 'Navegação', label: 'Assistente IA', to: '/assistente', icon: MessageSquareText },
      { id: 'nav-profissionais', group: 'Navegação', label: 'Profissionais', to: '/profissionais', icon: Users },
      { id: 'nav-clientes', group: 'Navegação', label: 'Clientes', to: '/clientes', icon: Building2 },
      { id: 'nav-alocacoes', group: 'Navegação', label: 'Alocações', to: '/alocacoes', icon: CalendarRange },
      { id: 'nav-vagas', group: 'Navegação', label: 'Vagas & Matching', to: '/vagas', icon: Briefcase },
      { id: 'nav-catalogos', group: 'Navegação', label: 'Catálogos & CSV', to: '/catalogos', icon: Database },
    ]
    if (hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')) {
      base.push(
        { id: 'nav-candidatos', group: 'Navegação', label: 'Candidatos', to: '/candidatos', icon: UserPlus },
        { id: 'nav-candidaturas', group: 'Navegação', label: 'Candidaturas', to: '/candidaturas', icon: GitBranch },
      )
    }
    if (hasRole('ADMIN')) {
      base.push(
        { id: 'nav-usuarios', group: 'Navegação', label: 'Usuários e permissões', to: '/usuarios', icon: ShieldCheck },
        { id: 'nav-auditoria', group: 'Navegação', label: 'Auditoria LGPD', to: '/auditoria', icon: FileSearch },
      )
    }
    return base
  }, [hasRole])

  useEffect(() => {
    if (open) {
      setQuery('')
      setActiveIndex(0)
      setEntityResults([])
      window.setTimeout(() => inputRef.current?.focus(), 0)
    }
  }, [open])

  useEffect(() => {
    if (!open) return
    const trimmed = query.trim()
    if (trimmed.length < 2) {
      setEntityResults([])
      setLoadingEntities(false)
      return
    }

    const q = trimmed.toLowerCase()
    if (isPreviewMode) {
      const items: CommandItem[] = [
        ...PREVIEW_COLABORADORES.filter((c) => c.nome.toLowerCase().includes(q)).map((c) => ({
          id: `col-${c.id}`,
          group: 'Profissionais',
          label: c.nome,
          meta: c.emailCorporativo,
          to: '/profissionais',
          icon: Users,
        })),
        ...PREVIEW_EMPRESAS.filter(
          (e) =>
            e.nomeFantasia.toLowerCase().includes(q) ||
            e.razaoSocial.toLowerCase().includes(q),
        ).map((e) => ({
          id: `emp-${e.id}`,
          group: 'Clientes',
          label: e.nomeFantasia,
          meta: `${e.cidade}/${e.uf}`,
          to: '/clientes',
          icon: Building2,
        })),
        ...PREVIEW_VAGAS.filter((v) => v.titulo.toLowerCase().includes(q)).map((v) => ({
          id: `vag-${v.id}`,
          group: 'Vagas',
          label: v.titulo,
          meta: v.status,
          to: '/vagas',
          icon: Briefcase,
        })),
      ]
      setEntityResults(items)
      return
    }

    let cancelled = false
    setLoadingEntities(true)
    const timer = window.setTimeout(async () => {
      try {
        const encoded = encodeURIComponent(trimmed)
        const [colRes, empRes, vagRes] = await Promise.allSettled([
          apiRequest<PagedModel<Colaborador>>(`/colaboradores?size=4&nome=${encoded}`),
          apiRequest<PagedModel<Empresa>>(`/empresas?size=4&nome=${encoded}`),
          apiRequest<PagedModel<Vaga>>(`/vagas?size=4&titulo=${encoded}`),
        ])
        if (cancelled) return

        const items: CommandItem[] = []
        if (colRes.status === 'fulfilled') {
          for (const c of colRes.value.content) {
            items.push({
              id: `col-${c.id}`,
              group: 'Profissionais',
              label: c.nome,
              meta: c.emailCorporativo,
              to: '/profissionais',
              icon: Users,
            })
          }
        }
        if (empRes.status === 'fulfilled') {
          for (const e of empRes.value.content) {
            items.push({
              id: `emp-${e.id}`,
              group: 'Clientes',
              label: e.nomeFantasia,
              meta: `${e.cidade}/${e.uf}`,
              to: '/clientes',
              icon: Building2,
            })
          }
        }
        if (vagRes.status === 'fulfilled') {
          for (const v of vagRes.value.content) {
            items.push({
              id: `vag-${v.id}`,
              group: 'Vagas',
              label: v.titulo,
              meta: v.status,
              to: '/vagas',
              icon: Briefcase,
            })
          }
        }
        setEntityResults(items)
      } finally {
        if (!cancelled) setLoadingEntities(false)
      }
    }, 180)

    return () => {
      cancelled = true
      window.clearTimeout(timer)
    }
  }, [open, query, isPreviewMode])

  const filteredItems = useMemo(() => {
    const q = query.trim().toLowerCase()
    const navMatches = q
      ? navigationItems.filter((item) => item.label.toLowerCase().includes(q))
      : navigationItems
    return [...navMatches, ...entityResults]
  }, [navigationItems, entityResults, query])

  useEffect(() => {
    setActiveIndex(0)
  }, [filteredItems.length])

  if (!open) return null

  const grouped = filteredItems.reduce<Array<{ title: string; items: Array<CommandItem & { flatIndex: number }> }>>(
    (acc, item, flatIndex) => {
      const existing = acc.find((g) => g.title === item.group)
      if (existing) {
        existing.items.push({ ...item, flatIndex })
      } else {
        acc.push({ title: item.group, items: [{ ...item, flatIndex }] })
      }
      return acc
    },
    [],
  )

  function handleSelect(item: CommandItem) {
    navigate(item.to)
    onClose()
  }

  function handleKeyDown(event: React.KeyboardEvent) {
    if (event.key === 'Escape') {
      event.preventDefault()
      onClose()
    } else if (event.key === 'ArrowDown') {
      event.preventDefault()
      setActiveIndex((prev) => Math.min(prev + 1, Math.max(0, filteredItems.length - 1)))
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setActiveIndex((prev) => Math.max(prev - 1, 0))
    } else if (event.key === 'Enter' && filteredItems[activeIndex]) {
      event.preventDefault()
      handleSelect(filteredItems[activeIndex])
    }
  }

  return (
    <div
      className="fixed inset-0 z-50 bg-backdrop flex items-start justify-center pt-[12vh] px-4"
      role="dialog"
      aria-modal="true"
      aria-label="Busca global"
      onClick={onClose}
    >
      <div
        style={{ boxShadow: 'var(--shadow-dialog)' }}
        className="w-full max-w-[540px] bg-surface border border-border-subtle rounded-[10px] overflow-hidden"
        onClick={(e) => e.stopPropagation()}
        onKeyDown={handleKeyDown}
      >
        <div className="flex items-center gap-2.5 px-4 h-12 border-b border-border-subtle">
          <Search className="w-4 h-4 text-ink-muted shrink-0" strokeWidth={1.75} />
          <input
            ref={inputRef}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Ir para página ou buscar profissional, cliente, vaga..."
            className="flex-1 bg-transparent text-[14px] text-ink placeholder:text-ink-subtle focus:outline-none"
          />
          <kbd className="text-[11px] font-medium text-ink-muted bg-canvas border border-border-subtle rounded-[4px] px-1.5 py-0.5 leading-none">
            Esc
          </kbd>
        </div>

        <div className="max-h-[340px] overflow-y-auto p-2">
          {loadingEntities && (
            <p className="px-3 py-2 text-[12px] text-ink-muted">Buscando registros...</p>
          )}
          {!loadingEntities && filteredItems.length === 0 && (
            <p className="px-3 py-6 text-center text-[13px] text-ink-muted">
              Nenhum resultado encontrado para &ldquo;{query}&rdquo;.
            </p>
          )}

          {grouped.map((group) => (
            <div key={group.title} className="mb-2 last:mb-0">
              <p className="px-2.5 py-1 text-[11px] font-medium uppercase tracking-[0.06em] text-ink-subtle">
                {group.title}
              </p>
              {group.items.map((item) => {
                const Icon = item.icon
                const active = item.flatIndex === activeIndex
                return (
                  <button
                    key={item.id}
                    type="button"
                    onMouseEnter={() => setActiveIndex(item.flatIndex)}
                    onClick={() => handleSelect(item)}
                    className={`w-full flex items-center justify-between gap-3 px-2.5 py-2 rounded-[6px] text-left transition-colors ${
                      active ? 'bg-brand-soft text-ink' : 'text-ink-secondary hover:bg-canvas'
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <Icon className="w-4 h-4 text-ink-muted shrink-0" strokeWidth={1.75} />
                      <span className="text-[13px] font-medium truncate">{item.label}</span>
                      {item.meta && (
                        <span className="text-[12px] text-ink-muted truncate">{item.meta}</span>
                      )}
                    </div>
                    {active && <ArrowRight className="w-3.5 h-3.5 text-brand shrink-0" />}
                  </button>
                )
              })}
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
