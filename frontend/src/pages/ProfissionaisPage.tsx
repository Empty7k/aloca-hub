import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { Search, SlidersHorizontal, Users } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_ALOCACOES,
  PREVIEW_CARGOS,
  PREVIEW_COLABORADORES,
  PREVIEW_EMPRESAS,
  PREVIEW_LINGUAGENS,
  PREVIEW_TRILHAS,
} from '../lib/demoPreviewData'
import {
  SENIORIDADE_LABELS,
  STATUS_ALOCACAO_LABELS,
  STATUS_COLABORADOR_LABELS,
  formatDate,
  formatPercent,
} from '../lib/format'
import type {
  Alocacao,
  CatalogoItem,
  Colaborador,
  Empresa,
  PagedModel,
  Senioridade,
  StatusColaborador,
} from '../types/api'
import { Avatar } from '../components/ui/Avatar'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { CapacityBar } from '../components/ui/CapacityBar'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Skeleton } from '../components/ui/Skeleton'
import { SlideOver } from '../components/ui/SlideOver'

const STATUS_TONE: Record<StatusColaborador, BadgeTone> = {
  DISPONIVEL: 'available',
  ALOCADO: 'active',
  FERIAS: 'partial',
  INATIVO: 'conflict',
}

export function ProfissionaisPage() {
  const { isPreviewMode, hasRole } = useAuth()
  const canSimulate = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')
  const navigate = useNavigate()

  const [searchInput, setSearchInput] = useState('')
  const [nome, setNome] = useState('')
  const [status, setStatus] = useState('')
  const [senioridade, setSenioridade] = useState('')
  const [cargoId, setCargoId] = useState('')
  const [trilhaId, setTrilhaId] = useState('')
  const [linguagemId, setLinguagemId] = useState('')
  const [page, setPage] = useState(0)
  const [selected, setSelected] = useState<Colaborador | null>(null)

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setNome(searchInput.trim())
      setPage(0)
    }, 250)
    return () => window.clearTimeout(timer)
  }, [searchInput])

  const catalogsQuery = useQuery({
    queryKey: ['profissionais', 'catalogos', isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        return {
          cargos: PREVIEW_CARGOS,
          trilhas: PREVIEW_TRILHAS,
          linguagens: PREVIEW_LINGUAGENS,
          empresas: PREVIEW_EMPRESAS,
        }
      }
      const [cargos, trilhas, linguagens, empresas] = await Promise.all([
        apiRequest<PagedModel<CatalogoItem>>('/cargos?page=0&size=100'),
        apiRequest<PagedModel<CatalogoItem>>('/trilhas?page=0&size=100'),
        apiRequest<PagedModel<CatalogoItem>>('/linguagens?page=0&size=100'),
        apiRequest<PagedModel<Empresa>>('/empresas?page=0&size=100'),
      ])
      return {
        cargos: cargos.content,
        trilhas: trilhas.content,
        linguagens: linguagens.content,
        empresas: empresas.content,
      }
    },
  })

  const colaboradoresQuery = useQuery<PagedModel<Colaborador>>({
    queryKey: [
      'colaboradores',
      page,
      nome,
      status,
      senioridade,
      cargoId,
      trilhaId,
      linguagemId,
      isPreviewMode,
    ],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_COLABORADORES.filter((c) => {
          if (nome && !c.nome.toLowerCase().includes(nome.toLowerCase())) return false
          if (status && c.status !== status) return false
          if (senioridade && c.senioridade !== senioridade) return false
          if (cargoId && String(c.cargoId) !== cargoId) return false
          if (trilhaId && String(c.trilhaId) !== trilhaId) return false
          if (linguagemId && !c.linguagemIds.includes(Number(linguagemId))) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 10, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '10' })
      if (nome) params.set('nome', nome)
      if (status) params.set('status', status)
      if (senioridade) params.set('senioridade', senioridade)
      if (cargoId) params.set('cargoId', cargoId)
      if (trilhaId) params.set('trilhaId', trilhaId)
      if (linguagemId) params.set('linguagemId', linguagemId)
      return apiRequest<PagedModel<Colaborador>>(`/colaboradores?${params.toString()}`)
    },
  })

  const historicoQuery = useQuery<Alocacao[]>({
    queryKey: ['colaborador-alocacoes', selected?.id, isPreviewMode],
    enabled: Boolean(selected),
    queryFn: async () => {
      if (!selected) return []
      if (isPreviewMode) {
        return PREVIEW_ALOCACOES.filter((a) => a.colaboradorId === selected.id)
      }
      const res = await apiRequest<PagedModel<Alocacao>>(
        `/alocacoes?page=0&size=20&colaboradorId=${selected.id}`,
      )
      return res.content
    },
  })

  const cargoMap = new Map((catalogsQuery.data?.cargos ?? []).map((c) => [c.id, c.nome]))
  const trilhaMap = new Map((catalogsQuery.data?.trilhas ?? []).map((t) => [t.id, t.nome]))
  const linguagemMap = new Map((catalogsQuery.data?.linguagens ?? []).map((l) => [l.id, l.nome]))
  const empresaMap = new Map((catalogsQuery.data?.empresas ?? []).map((e) => [e.id, e.nomeFantasia]))

  const rows = colaboradoresQuery.data?.content ?? []
  const totalElements = colaboradoresQuery.data?.page.totalElements ?? 0
  const totalPages = colaboradoresQuery.data?.page.totalPages ?? 1

  return (
    <div className="space-y-5">
      {/* Filter bar */}
      <Card className="p-4">
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-6 gap-3">
          <div className="relative xl:col-span-2">
            <Search
              className="w-3.5 h-3.5 text-ink-muted absolute left-3 top-1/2 -translate-y-1/2"
              strokeWidth={1.75}
            />
            <input
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Buscar profissional por nome..."
              className="w-full h-9 pl-8 pr-3 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand"
            />
          </div>

          <select
            aria-label="Filtrar por status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todos os status</option>
            {(Object.keys(STATUS_COLABORADOR_LABELS) as StatusColaborador[]).map((s) => (
              <option key={s} value={s}>
                {STATUS_COLABORADOR_LABELS[s]}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por senioridade"
            value={senioridade}
            onChange={(e) => {
              setSenioridade(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todas as senioridades</option>
            {(Object.keys(SENIORIDADE_LABELS) as Senioridade[]).map((s) => (
              <option key={s} value={s}>
                {SENIORIDADE_LABELS[s]}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por trilha"
            value={trilhaId}
            onChange={(e) => {
              setTrilhaId(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todas as trilhas</option>
            {(catalogsQuery.data?.trilhas ?? []).map((t) => (
              <option key={t.id} value={t.id}>
                {t.nome}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por tecnologia"
            value={linguagemId}
            onChange={(e) => {
              setLinguagemId(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todas as tecnologias</option>
            {(catalogsQuery.data?.linguagens ?? []).map((l) => (
              <option key={l.id} value={l.id}>
                {l.nome}
              </option>
            ))}
          </select>
        </div>

        {(cargoId || trilhaId || linguagemId || status || senioridade || nome) && (
          <div className="mt-3 flex items-center justify-between text-[12px]">
            <span className="text-ink-muted tabular-nums">
              {totalElements} profissional(is) encontrado(s)
            </span>
            <button
              type="button"
              onClick={() => {
                setSearchInput('')
                setNome('')
                setStatus('')
                setSenioridade('')
                setCargoId('')
                setTrilhaId('')
                setLinguagemId('')
                setPage(0)
              }}
              className="text-brand hover:underline"
            >
              Limpar filtros
            </button>
          </div>
        )}
      </Card>

      {/* Table */}
      <Card>
        {colaboradoresQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={Users}
            title="Nenhum profissional encontrado"
            description="Ajuste os filtros combinados para visualizar outros colaboradores."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Profissional</th>
                  <th className="py-3 px-4 font-medium">Cargo / Trilha</th>
                  <th className="py-3 px-4 font-medium">Senioridade</th>
                  <th className="py-3 px-4 font-medium">Tecnologias</th>
                  <th className="py-3 px-4 font-medium w-[170px]">Ocupação atual</th>
                  <th className="py-3 px-5 font-medium">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((col) => (
                  <tr
                    key={col.id}
                    onClick={() => setSelected(col)}
                    className="hover:bg-canvas transition-colors cursor-pointer"
                  >
                    <td className="py-3 px-5">
                      <div className="flex items-center gap-3 min-w-[200px]">
                        <Avatar name={col.nome} size="sm" />
                        <div className="min-w-0">
                          <p className="font-medium text-ink truncate">{col.nome}</p>
                          <p className="text-[12px] text-ink-muted truncate">
                            {col.emailCorporativo}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <p className="text-ink truncate">{cargoMap.get(col.cargoId) ?? `Cargo #${col.cargoId}`}</p>
                      <p className="text-[12px] text-ink-muted truncate">
                        {col.trilhaId ? (trilhaMap.get(col.trilhaId) ?? `Trilha #${col.trilhaId}`) : 'Sem trilha'}
                      </p>
                    </td>
                    <td className="py-3 px-4 text-ink-secondary">
                      {SENIORIDADE_LABELS[col.senioridade] ?? col.senioridade}
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex flex-wrap gap-1">
                        {col.linguagemIds.slice(0, 3).map((id) => (
                          <Badge key={id} tone="neutral">
                            {linguagemMap.get(id) ?? `#${id}`}
                          </Badge>
                        ))}
                        {col.linguagemIds.length > 3 && (
                          <Badge tone="neutral">+{col.linguagemIds.length - 3}</Badge>
                        )}
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <CapacityBar percentage={col.ocupacaoAtualPercentual} />
                    </td>
                    <td className="py-3 px-5">
                      <Badge tone={STATUS_TONE[col.status]} dot>
                        {STATUS_COLABORADOR_LABELS[col.status] ?? col.status}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {totalPages > 1 && (
          <div className="flex items-center justify-between px-5 py-3 border-t border-border-subtle text-[12px]">
            <span className="text-ink-muted tabular-nums">
              Página {page + 1} de {totalPages}
            </span>
            <div className="flex gap-2">
              <Button size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                Anterior
              </Button>
              <Button
                size="sm"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Próxima
              </Button>
            </div>
          </div>
        )}
      </Card>

      <SlideOver
        open={Boolean(selected)}
        title={selected?.nome ?? ''}
        subtitle={selected?.emailCorporativo}
        onClose={() => setSelected(null)}
      >
        {selected && (
          <div className="space-y-5">
            <div className="flex items-center justify-between gap-3">
              <Badge tone={STATUS_TONE[selected.status]} dot>
                {STATUS_COLABORADOR_LABELS[selected.status]}
              </Badge>
              {canSimulate && (
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => navigate(`/assistente?colaboradorId=${selected.id}`)}
                >
                  <SlidersHorizontal className="w-3.5 h-3.5" strokeWidth={1.75} />
                  Simular alocação
                </Button>
              )}
            </div>

            <div className="grid grid-cols-2 gap-3 text-[13px] rounded-[8px] border border-border-subtle bg-canvas p-4">
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Cargo</p>
                <p className="font-medium text-ink">
                  {cargoMap.get(selected.cargoId) ?? `#${selected.cargoId}`}
                </p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Senioridade</p>
                <p className="font-medium text-ink">{SENIORIDADE_LABELS[selected.senioridade]}</p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Trilha</p>
                <p className="font-medium text-ink">
                  {selected.trilhaId ? trilhaMap.get(selected.trilhaId) ?? `#${selected.trilhaId}` : '—'}
                </p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Admissão</p>
                <p className="font-medium text-ink tabular-nums">
                  {formatDate(selected.dataAdmissao)}
                </p>
              </div>
              <div className="col-span-2 pt-2 border-t border-border-subtle">
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted mb-1.5">
                  Ocupação atual ativa
                </p>
                <CapacityBar percentage={selected.ocupacaoAtualPercentual} />
              </div>
            </div>

            <div>
              <h3 className="text-[13px] font-semibold text-ink mb-2">Tecnologias</h3>
              <div className="flex flex-wrap gap-1.5">
                {selected.linguagemIds.length === 0 ? (
                  <p className="text-[12px] text-ink-muted">Nenhuma linguagem associada.</p>
                ) : (
                  selected.linguagemIds.map((id) => (
                    <Badge key={id} tone="neutral">
                      {linguagemMap.get(id) ?? `#${id}`}
                    </Badge>
                  ))
                )}
              </div>
            </div>

            <div>
              <h3 className="text-[13px] font-semibold text-ink mb-2">Histórico de alocações</h3>
              {historicoQuery.isLoading ? (
                <Skeleton className="h-16 w-full" />
              ) : (historicoQuery.data ?? []).length === 0 ? (
                <p className="text-[12px] text-ink-muted">
                  Nenhuma alocação registrada para este profissional.
                </p>
              ) : (
                <div className="space-y-2">
                  {(historicoQuery.data ?? []).map((a) => (
                    <div
                      key={a.id}
                      className="rounded-[8px] border border-border-subtle bg-canvas p-3 text-[12px] space-y-1"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <p className="font-medium text-ink truncate">{a.projeto}</p>
                        <Badge tone={a.status === 'ATIVA' ? 'active' : 'neutral'}>
                          {STATUS_ALOCACAO_LABELS[a.status]}
                        </Badge>
                      </div>
                      <p className="text-ink-muted">
                        {empresaMap.get(a.empresaId) ?? 'Cliente'} · {a.funcao} ·{' '}
                        <span className="tabular-nums">{formatPercent(a.percentualDedicacao)}</span>
                      </p>
                      <p className="text-ink-subtle tabular-nums">
                        {formatDate(a.dataInicio)} — {formatDate(a.dataFimPrevista)}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </SlideOver>
    </div>
  )
}
