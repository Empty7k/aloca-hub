import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import {
  Users,
  UserCheck,
  Clock,
  Briefcase,
  CalendarClock,
  AlertTriangle,
  ArrowUpRight,
  RefreshCw,
  CalendarRange,
  CheckCircle2,
  Info,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_ALOCACOES,
  PREVIEW_COLABORADORES,
  PREVIEW_EMPRESAS,
  getPreviewDashboard,
} from '../lib/demoPreviewData'
import {
  STATUS_ALOCACAO_LABELS,
  daysUntil,
  formatDate,
  formatPercent,
  formatShortDate,
  labelForSenioridade,
  labelForStatusCandidato,
} from '../lib/format'
import type {
  Alocacao,
  Colaborador,
  DashboardResumo,
  Empresa,
  PagedModel,
  StatusAlocacao,
} from '../types/api'
import { Avatar } from '../components/ui/Avatar'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { CapacityBar } from '../components/ui/CapacityBar'
import { Card, CardHeader } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Skeleton } from '../components/ui/Skeleton'

const DAY_WINDOWS = [15, 30, 60] as const

const ALLOCATION_BADGE_TONE: Record<StatusAlocacao, BadgeTone> = {
  ATIVA: 'active',
  PLANEJADA: 'partial',
  ENCERRADA: 'neutral',
  CANCELADA: 'conflict',
}

interface DashboardBundle {
  resumo: DashboardResumo
  alocacoes: Alocacao[]
  colaboradoresMap: Map<string, Colaborador>
  empresasMap: Map<string, Empresa>
}

export function DashboardPage() {
  const { isPreviewMode } = useAuth()
  const [diasAviso, setDiasAviso] = useState<number>(30)

  const query = useQuery<DashboardBundle>({
    queryKey: ['dashboard', diasAviso, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        return {
          resumo: getPreviewDashboard(diasAviso),
          alocacoes: PREVIEW_ALOCACOES,
          colaboradoresMap: new Map(PREVIEW_COLABORADORES.map((c) => [c.id, c])),
          empresasMap: new Map(PREVIEW_EMPRESAS.map((e) => [e.id, e])),
        }
      }

      const [resumo, alocPage, colPage, empPage] = await Promise.all([
        apiRequest<DashboardResumo>(`/dashboard/resumo?diasAviso=${diasAviso}`),
        apiRequest<PagedModel<Alocacao>>('/alocacoes?page=0&size=8'),
        apiRequest<PagedModel<Colaborador>>('/colaboradores?page=0&size=100'),
        apiRequest<PagedModel<Empresa>>('/empresas?page=0&size=100'),
      ])

      return {
        resumo,
        alocacoes: alocPage.content,
        colaboradoresMap: new Map(colPage.content.map((c) => [c.id, c])),
        empresasMap: new Map(empPage.content.map((e) => [e.id, e])),
      }
    },
  })

  const resumo = query.data?.resumo

  const alertas = useMemo(() => {
    if (!resumo) return []
    const items: Array<{
      id: string
      tone: 'conflict' | 'partial' | 'active' | 'available'
      title: string
      description: string
      to: string
    }> = []

    const criticos = resumo.alocacoesProximasVencimento.filter(
      (a) => daysUntil(a.dataFimPrevista) <= 15,
    ).length
    if (criticos > 0) {
      items.push({
        id: 'vencimento-critico',
        tone: 'conflict',
        title: `${criticos} ${criticos === 1 ? 'alocação vence' : 'alocações vencem'} em até 15 dias`,
        description: 'Priorize renovação contratual ou realocação para evitar ociosidade.',
        to: '/alocacoes',
      })
    }

    if (resumo.colaboradoresDisponiveis > 0) {
      items.push({
        id: 'bench',
        tone: 'partial',
        title: `${resumo.colaboradoresDisponiveis} ${resumo.colaboradoresDisponiveis === 1 ? 'profissional disponível' : 'profissionais disponíveis'} no bench`,
        description: 'Verifique vagas abertas e utilize o matching técnico para acelerar alocação.',
        to: '/vagas',
      })
    }

    if (resumo.colaboradoresParcialmenteAlocados > 0) {
      items.push({
        id: 'subutilizados',
        tone: 'active',
        title: `${resumo.colaboradoresParcialmenteAlocados} ${resumo.colaboradoresParcialmenteAlocados === 1 ? 'profissional com' : 'profissionais com'} alocação parcial`,
        description: 'Há capacidade residual disponível abaixo de 100% para projetos curtos.',
        to: '/profissionais',
      })
    }

    if (resumo.alocacoesPlanejadas > 0) {
      items.push({
        id: 'planejadas',
        tone: 'active',
        title: `${resumo.alocacoesPlanejadas} ${resumo.alocacoesPlanejadas === 1 ? 'alocação planejada' : 'alocações planejadas'} aguardando ativação`,
        description: 'Acompanhe as datas previstas de início na operação.',
        to: '/alocacoes',
      })
    }

    if (resumo.vagasAbertas > 0 && items.length < 4) {
      items.push({
        id: 'vagas-abertas',
        tone: 'available',
        title: `${resumo.vagasAbertas} ${resumo.vagasAbertas === 1 ? 'vaga aberta' : 'vagas abertas'} em andamento`,
        description: 'Consulte o ranking de compatibilidade entre candidatos e bench interno.',
        to: '/vagas',
      })
    }

    return items
  }, [resumo])

  if (query.isError) {
    return (
      <Card>
        <EmptyState
          icon={AlertTriangle}
          title="Não foi possível carregar o dashboard"
          description="Verifique a conexão com a API do AlocaHub e tente novamente."
          action={
            <Button variant="primary" size="sm" onClick={() => void query.refetch()}>
              <RefreshCw className="w-3.5 h-3.5" />
              Tentar novamente
            </Button>
          }
        />
      </Card>
    )
  }

  return (
    <div className="space-y-6">
      {/* Page intro + segmented window selector */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h2 className="text-[20px] font-semibold text-ink tracking-[-0.02em]">
            Visão executiva
          </h2>
          <p className="text-[13px] text-ink-muted mt-0.5">
            Capacidade da equipe, alocações em vigor e alertas operacionais da consultoria.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <div
            className="inline-flex items-center p-0.5 bg-surface border border-border-subtle rounded-[6px]"
            role="group"
            aria-label="Janela de aviso de encerramento"
          >
            {DAY_WINDOWS.map((windowDays) => {
              const active = diasAviso === windowDays
              return (
                <button
                  key={windowDays}
                  type="button"
                  onClick={() => setDiasAviso(windowDays)}
                  className={`h-7 px-2.5 text-[12px] font-medium rounded-[5px] transition-colors tabular-nums ${
                    active
                      ? 'bg-brand text-white'
                      : 'text-ink-secondary hover:text-ink hover:bg-canvas'
                  }`}
                >
                  {windowDays} dias
                </button>
              )
            })}
          </div>
          <Button
            variant="secondary"
            size="sm"
            onClick={() => void query.refetch()}
            disabled={query.isFetching}
            title="Atualizar dados"
            aria-label="Atualizar dados"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${query.isFetching ? 'animate-spin' : ''}`} />
          </Button>
        </div>
      </div>

      {/* KPI Row — 6 minimalist metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-3.5">
        <KpiCard
          label="Profissionais ativos"
          value={resumo?.colaboradoresAtivos}
          subtitle={`${resumo?.empresasAtivas ?? 0} clientes ativos`}
          icon={Users}
          loading={query.isLoading}
        />
        <KpiCard
          label="Disponíveis (bench)"
          value={resumo?.colaboradoresDisponiveis}
          subtitle="Prontos para alocação"
          icon={UserCheck}
          accent="available"
          loading={query.isLoading}
        />
        <KpiCard
          label="Parcialmente alocados"
          value={resumo?.colaboradoresParcialmenteAlocados}
          subtitle="Capacidade abaixo de 100%"
          icon={Clock}
          accent="partial"
          loading={query.isLoading}
        />
        <KpiCard
          label="Totalmente alocados"
          value={resumo?.colaboradoresTotalmenteAlocados}
          subtitle="Dedicação em 100%"
          icon={CheckCircle2}
          accent="brand"
          loading={query.isLoading}
        />
        <KpiCard
          label="Vagas ativas"
          value={resumo?.vagasAbertas}
          subtitle={`${resumo?.candidatosAtivos ?? 0} candidatos`}
          icon={Briefcase}
          loading={query.isLoading}
        />
        <KpiCard
          label="Alocações planejadas"
          value={resumo?.alocacoesPlanejadas}
          subtitle={`${resumo?.alocacoesAtivas ?? 0} em execução`}
          icon={CalendarClock}
          loading={query.isLoading}
        />
      </div>

      {/* Capacity Overview + Operational Alerts */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
        <Card className="lg:col-span-7 flex flex-col">
          <CardHeader
            title="Visão de capacidade"
            description="Distribuição atual da força de trabalho ativa por faixa de ocupação."
            action={
              resumo && (
                <div className="text-right">
                  <p className="text-[11px] uppercase tracking-[0.05em] text-ink-muted">
                    Taxa de ocupação
                  </p>
                  <p className="text-[18px] font-semibold text-ink tabular-nums leading-tight">
                    {formatPercent(resumo.taxaOcupacaoPercentual)}
                  </p>
                </div>
              )
            }
          />
          <div className="p-5 flex-1 flex flex-col justify-between gap-6">
            {query.isLoading || !resumo ? (
              <div className="space-y-4">
                <Skeleton className="h-3.5 w-full" />
                <Skeleton className="h-4 w-2/3" />
                <div className="grid grid-cols-2 gap-4 pt-4">
                  <Skeleton className="h-24 w-full" />
                  <Skeleton className="h-24 w-full" />
                </div>
              </div>
            ) : (
              <>
                <CapacityDistribution resumo={resumo} />

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-6 pt-5 border-t border-border-subtle">
                  <MiniBreakdown
                    title="Por senioridade"
                    entries={Object.entries(resumo.colaboradoresPorSenioridade).map(([k, v]) => ({
                      label: labelForSenioridade(k),
                      value: v,
                    }))}
                    barColor="bg-brand"
                  />
                  <MiniBreakdown
                    title="Pipeline de candidatos"
                    entries={Object.entries(resumo.candidatosPorStatus).map(([k, v]) => ({
                      label: labelForStatusCandidato(k),
                      value: v,
                    }))}
                    barColor="bg-accent"
                  />
                </div>
              </>
            )}
          </div>
        </Card>

        <Card className="lg:col-span-5 flex flex-col">
          <CardHeader
            title="Alertas operacionais"
            description="Pontos de atenção priorizados automaticamente."
            action={
              !query.isLoading && (
                <Badge tone={alertas.some((a) => a.tone === 'conflict') ? 'conflict' : 'neutral'}>
                  {alertas.length} {alertas.length === 1 ? 'item' : 'itens'}
                </Badge>
              )
            }
          />
          <div className="p-4 flex-1">
            {query.isLoading ? (
              <div className="space-y-3">
                <Skeleton className="h-16 w-full" />
                <Skeleton className="h-16 w-full" />
                <Skeleton className="h-16 w-full" />
              </div>
            ) : alertas.length === 0 ? (
              <EmptyState
                icon={CheckCircle2}
                title="Operação em equilíbrio"
                description="Nenhum alerta crítico de vencimento ou capacidade para a janela selecionada."
              />
            ) : (
              <ul className="space-y-2.5">
                {alertas.map((alert) => {
                  const Icon =
                    alert.tone === 'conflict'
                      ? AlertTriangle
                      : alert.tone === 'partial'
                        ? Clock
                        : alert.tone === 'available'
                          ? CheckCircle2
                          : Info
                  const iconStyle =
                    alert.tone === 'conflict'
                      ? 'text-state-conflict bg-state-conflict-bg border-state-conflict-border'
                      : alert.tone === 'partial'
                        ? 'text-state-partial bg-state-partial-bg border-state-partial-border'
                        : alert.tone === 'available'
                          ? 'text-state-available bg-state-available-bg border-state-available-border'
                          : 'text-state-active bg-state-active-bg border-state-active-border'

                  return (
                    <li key={alert.id}>
                      <Link
                        to={alert.to}
                        className="group flex items-start gap-3 p-3 rounded-[6px] border border-border-subtle hover:border-border-strong hover:bg-canvas transition-colors"
                      >
                        <div
                          className={`w-7 h-7 rounded-[6px] border flex items-center justify-center shrink-0 mt-0.5 ${iconStyle}`}
                        >
                          <Icon className="w-3.5 h-3.5" strokeWidth={1.75} />
                        </div>
                        <div className="min-w-0 flex-1">
                          <p className="text-[13px] font-medium text-ink leading-snug">
                            {alert.title}
                          </p>
                          <p className="text-[12px] text-ink-muted mt-0.5 leading-snug">
                            {alert.description}
                          </p>
                        </div>
                        <ArrowUpRight
                          className="w-3.5 h-3.5 text-ink-subtle group-hover:text-brand shrink-0 mt-1 transition-colors"
                          strokeWidth={1.75}
                        />
                      </Link>
                    </li>
                  )
                })}
              </ul>
            )}
          </div>
        </Card>
      </div>

      {/* Recent Allocations Table + Upcoming Endings */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
        <Card className="lg:col-span-8 overflow-hidden">
          <CardHeader
            title="Alocações recentes"
            description="Últimos vínculos registrados entre consultores e clientes."
            action={
              <Link
                to="/alocacoes"
                className="inline-flex items-center gap-1 text-[12px] font-medium text-brand hover:text-brand-hover"
              >
                Ver todas
                <ArrowUpRight className="w-3.5 h-3.5" />
              </Link>
            }
          />
          {query.isLoading ? (
            <div className="p-5 space-y-3">
              <Skeleton className="h-9 w-full" />
              <Skeleton className="h-9 w-full" />
              <Skeleton className="h-9 w-full" />
            </div>
          ) : !query.data || query.data.alocacoes.length === 0 ? (
            <EmptyState
              icon={CalendarRange}
              title="Nenhuma alocação registrada"
              description="Quando novos vínculos de consultores forem criados, eles aparecerão aqui."
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-border-subtle bg-surface-elevated">
                    <th className="px-5 py-2.5 text-[11px] font-medium uppercase tracking-[0.05em] text-ink-muted">
                      Profissional
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-[0.05em] text-ink-muted">
                      Projeto / Cliente
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-[0.05em] text-ink-muted w-[140px]">
                      Dedicação
                    </th>
                    <th className="px-4 py-2.5 text-[11px] font-medium uppercase tracking-[0.05em] text-ink-muted">
                      Período
                    </th>
                    <th className="px-5 py-2.5 text-[11px] font-medium uppercase tracking-[0.05em] text-ink-muted text-right">
                      Status
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border-subtle">
                  {query.data.alocacoes.map((aloc) => {
                    const colaborador = query.data.colaboradoresMap.get(aloc.colaboradorId)
                    const empresa = query.data.empresasMap.get(aloc.empresaId)
                    const nomeColab = colaborador?.nome ?? 'Profissional'
                    return (
                      <tr
                        key={aloc.id}
                        className="hover:bg-canvas transition-colors"
                      >
                        <td className="px-5 py-3">
                          <div className="flex items-center gap-2.5 min-w-0">
                            <Avatar name={nomeColab} size="sm" />
                            <div className="min-w-0">
                              <p className="text-[13px] font-medium text-ink truncate">
                                {nomeColab}
                              </p>
                              <p className="text-[12px] text-ink-muted truncate">{aloc.funcao}</p>
                            </div>
                          </div>
                        </td>
                        <td className="px-4 py-3">
                          <p className="text-[13px] font-medium text-ink truncate">
                            {aloc.projeto}
                          </p>
                          <p className="text-[12px] text-ink-muted truncate">
                            {empresa?.nomeFantasia ?? 'Cliente'}
                          </p>
                        </td>
                        <td className="px-4 py-3">
                          <CapacityBar percentage={aloc.percentualDedicacao} />
                        </td>
                        <td className="px-4 py-3 text-[12px] text-ink-secondary tabular-nums whitespace-nowrap">
                          {formatShortDate(aloc.dataInicio)} — {formatShortDate(aloc.dataFimPrevista)}
                        </td>
                        <td className="px-5 py-3 text-right">
                          <Badge tone={ALLOCATION_BADGE_TONE[aloc.status]} dot>
                            {STATUS_ALOCACAO_LABELS[aloc.status]}
                          </Badge>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        <Card className="lg:col-span-4 flex flex-col">
          <CardHeader
            title="Próximos encerramentos"
            description={`Alocações ativas vencendo nos próximos ${diasAviso} dias.`}
          />
          <div className="p-4 flex-1">
            {query.isLoading || !resumo ? (
              <div className="space-y-3">
                <Skeleton className="h-14 w-full" />
                <Skeleton className="h-14 w-full" />
              </div>
            ) : resumo.alocacoesProximasVencimento.length === 0 ? (
              <EmptyState
                icon={CalendarClock}
                title="Sem encerramentos próximos"
                description={`Nenhuma alocação ativa possui término previsto nos próximos ${diasAviso} dias.`}
              />
            ) : (
              <ul className="divide-y divide-border-subtle">
                {resumo.alocacoesProximasVencimento.map((item) => {
                  const dias = daysUntil(item.dataFimPrevista)
                  const tone: BadgeTone = dias <= 7 ? 'conflict' : dias <= 15 ? 'partial' : 'neutral'
                  return (
                    <li key={item.alocacaoId} className="py-3 first:pt-1 last:pb-1">
                      <div className="flex items-start justify-between gap-3">
                        <div className="min-w-0">
                          <p className="text-[13px] font-medium text-ink truncate">
                            {item.colaboradorNome}
                          </p>
                          <p className="text-[12px] text-ink-muted truncate mt-0.5">
                            {item.projeto} · {item.empresaNomeFantasia}
                          </p>
                          <p className="text-[11px] text-ink-subtle tabular-nums mt-1">
                            Previsto para {formatDate(item.dataFimPrevista)}
                          </p>
                        </div>
                        <Badge tone={tone}>
                          {dias <= 0 ? 'Hoje' : `${dias}d`}
                        </Badge>
                      </div>
                    </li>
                  )
                })}
              </ul>
            )}
          </div>
        </Card>
      </div>
    </div>
  )
}

interface KpiCardProps {
  label: string
  value: number | undefined
  subtitle: string
  icon: typeof Users
  accent?: 'default' | 'available' | 'partial' | 'brand'
  loading: boolean
}

function KpiCard({
  label,
  value,
  subtitle,
  icon: Icon,
  accent = 'default',
  loading,
}: KpiCardProps) {
  const iconTone =
    accent === 'available'
      ? 'text-state-available bg-state-available-bg'
      : accent === 'partial'
        ? 'text-state-partial bg-state-partial-bg'
        : accent === 'brand'
          ? 'text-brand bg-brand-soft'
          : 'text-ink-secondary bg-surface-subtle'

  return (
    <Card className="p-4 flex flex-col justify-between gap-3 hover:border-border-strong transition-colors">
      <div className="flex items-start justify-between gap-2">
        <span className="text-[12px] font-medium text-ink-muted leading-snug">{label}</span>
        <span className={`w-7 h-7 rounded-[6px] flex items-center justify-center shrink-0 ${iconTone}`}>
          <Icon className="w-3.5 h-3.5" strokeWidth={1.75} />
        </span>
      </div>
      <div>
        {loading ? (
          <Skeleton className="h-7 w-12 mb-1" />
        ) : (
          <p className="text-[24px] font-semibold text-ink tracking-[-0.025em] tabular-nums leading-none">
            {value ?? 0}
          </p>
        )}
        <p className="text-[11px] text-ink-subtle mt-1.5 truncate">{subtitle}</p>
      </div>
    </Card>
  )
}

function CapacityDistribution({ resumo }: { resumo: DashboardResumo }) {
  const total = Math.max(
    resumo.colaboradoresAtivos,
    resumo.colaboradoresTotalmenteAlocados +
      resumo.colaboradoresParcialmenteAlocados +
      resumo.colaboradoresDisponiveis,
  )
  const pct = (value: number) => (total === 0 ? 0 : (value / total) * 100)

  const segments = [
    {
      label: 'Totalmente alocados',
      value: resumo.colaboradoresTotalmenteAlocados,
      color: 'bg-brand',
    },
    {
      label: 'Parcialmente alocados',
      value: resumo.colaboradoresParcialmenteAlocados,
      color: 'bg-accent',
    },
    {
      label: 'Disponíveis (bench)',
      value: resumo.colaboradoresDisponiveis,
      color: 'bg-capacity-bench',
    },
  ]

  return (
    <div className="space-y-3">
      <div className="h-3 w-full rounded-[6px] bg-surface-subtle overflow-hidden flex">
        {segments.map((seg) => {
          const width = pct(seg.value)
          if (width <= 0) return null
          return (
            <div
              key={seg.label}
              className={`${seg.color} h-full transition-all duration-300 border-r border-surface last:border-r-0`}
              style={{ width: `${width}%` }}
              title={`${seg.label}: ${seg.value}`}
            />
          )
        })}
      </div>

      <div className="flex flex-wrap items-center gap-x-5 gap-y-2">
        {segments.map((seg) => (
          <div key={seg.label} className="flex items-center gap-2 text-[12px]">
            <span className={`w-2.5 h-2.5 rounded-[3px] ${seg.color}`} aria-hidden="true" />
            <span className="text-ink-secondary">{seg.label}</span>
            <span className="font-semibold text-ink tabular-nums">{seg.value}</span>
          </div>
        ))}
      </div>
    </div>
  )
}

function MiniBreakdown({
  title,
  entries,
  barColor,
}: {
  title: string
  entries: Array<{ label: string; value: number }>
  barColor: string
}) {
  const max = Math.max(1, ...entries.map((e) => e.value))

  return (
    <div>
      <p className="text-[12px] font-medium text-ink-muted mb-3">{title}</p>
      {entries.length === 0 ? (
        <p className="text-[12px] text-ink-subtle">Sem registros ainda.</p>
      ) : (
        <div className="space-y-2.5">
          {entries.map((entry) => (
            <div key={entry.label} className="space-y-1">
              <div className="flex items-center justify-between text-[12px]">
                <span className="text-ink-secondary">{entry.label}</span>
                <span className="font-medium text-ink tabular-nums">{entry.value}</span>
              </div>
              <div className="h-1.5 bg-surface-track rounded-full overflow-hidden">
                <div
                  className={`h-full ${barColor} rounded-full transition-all duration-300`}
                  style={{ width: `${(entry.value / max) * 100}%` }}
                />
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
