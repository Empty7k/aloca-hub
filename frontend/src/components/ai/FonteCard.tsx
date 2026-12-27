import { Link } from 'react-router-dom'
import { ArrowUpRight, Briefcase, UserPlus, Users } from 'lucide-react'
import type { AiFonte } from '../../types/api'
import { Badge } from '../ui/Badge'

const TYPE_META: Record<string, { label: string; to: string; icon: typeof Users }> = {
  COLABORADOR: { label: 'Colaborador', to: '/profissionais', icon: Users },
  VAGA: { label: 'Vaga', to: '/vagas', icon: Briefcase },
  CANDIDATO: { label: 'Candidato', to: '/candidatos', icon: UserPlus },
}

export function FonteCard({ fonte }: { fonte: AiFonte }) {
  const meta = TYPE_META[fonte.tipo] ?? {
    label: fonte.tipo || 'Registro',
    to: '/',
    icon: Users,
  }
  const Icon = meta.icon
  const scorePct = typeof fonte.score === 'number' ? Math.round(fonte.score * 100) : null
  const senioridade =
    typeof fonte.metadados?.senioridade === 'string' ? fonte.metadados.senioridade : null
  const status = typeof fonte.metadados?.status === 'string' ? fonte.metadados.status : null
  const trilha = typeof fonte.metadados?.trilha === 'string' ? fonte.metadados.trilha : null

  return (
    <Link
      to={meta.to}
      className="group block p-3 rounded-[8px] border border-border-subtle bg-canvas hover:border-border-strong transition-colors"
    >
      <div className="flex items-start justify-between gap-2">
        <div className="flex items-center gap-2 min-w-0">
          <Icon className="w-3.5 h-3.5 text-brand shrink-0" strokeWidth={1.75} />
          <span className="text-[11px] font-medium uppercase tracking-[0.04em] text-ink-muted">
            {meta.label}
          </span>
        </div>
        <div className="flex items-center gap-1.5 shrink-0">
          {scorePct !== null && (
            <span className="text-[11px] font-medium text-accent-ink tabular-nums">
              {scorePct}%
            </span>
          )}
          <ArrowUpRight className="w-3.5 h-3.5 text-ink-subtle group-hover:text-ink transition-colors" />
        </div>
      </div>
      <p className="text-[13px] font-medium text-ink mt-1.5 truncate">{fonte.titulo || 'Sem título'}</p>
      {(senioridade || status || trilha) && (
        <div className="flex flex-wrap gap-1.5 mt-2">
          {senioridade && <Badge tone="neutral">{senioridade}</Badge>}
          {trilha && <Badge tone="neutral">{trilha}</Badge>}
          {status && <Badge tone="active">{status}</Badge>}
        </div>
      )}
    </Link>
  )
}
