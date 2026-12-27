import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Briefcase, Search, Target } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_COLABORADORES,
  PREVIEW_EMPRESAS,
  PREVIEW_LINGUAGENS,
  PREVIEW_VAGAS,
} from '../lib/demoPreviewData'
import {
  SENIORIDADE_LABELS,
  STATUS_VAGA_LABELS,
  formatDate,
} from '../lib/format'
import type {
  CatalogoItem,
  Empresa,
  MatchingVagaResponse,
  PagedModel,
  Senioridade,
  StatusVaga,
  Vaga,
} from '../types/api'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Skeleton } from '../components/ui/Skeleton'
import { SlideOver } from '../components/ui/SlideOver'

const VAGA_TONE: Record<StatusVaga, BadgeTone> = {
  ABERTA: 'available',
  EM_ANDAMENTO: 'active',
  FECHADA: 'neutral',
  CANCELADA: 'conflict',
}

export function VagasPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const canViewCandidates = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')

  const [searchInput, setSearchInput] = useState('')
  const [titulo, setTitulo] = useState('')
  const [status, setStatus] = useState('')
  const [senioridade, setSenioridade] = useState('')
  const [page, setPage] = useState(0)

  const [matchingVaga, setMatchingVaga] = useState<Vaga | null>(null)
  const [minScore, setMinScore] = useState(50)

  useEffect(() => {
    const t = window.setTimeout(() => {
      setTitulo(searchInput.trim())
      setPage(0)
    }, 250)
    return () => window.clearTimeout(t)
  }, [searchInput])

  const refsQuery = useQuery({
    queryKey: ['vagas', 'refs', isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        return { empresas: PREVIEW_EMPRESAS, linguagens: PREVIEW_LINGUAGENS }
      }
      const [emps, langs] = await Promise.all([
        apiRequest<PagedModel<Empresa>>('/empresas?page=0&size=100'),
        apiRequest<PagedModel<CatalogoItem>>('/linguagens?page=0&size=100'),
      ])
      return { empresas: emps.content, linguagens: langs.content }
    },
  })

  const vagasQuery = useQuery<PagedModel<Vaga>>({
    queryKey: ['vagas', page, titulo, status, senioridade, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_VAGAS.filter((v) => {
          if (titulo && !v.titulo.toLowerCase().includes(titulo.toLowerCase())) return false
          if (status && v.status !== status) return false
          if (senioridade && v.senioridade !== senioridade) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 10, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '10' })
      if (titulo) params.set('titulo', titulo)
      if (status) params.set('status', status)
      if (senioridade) params.set('senioridade', senioridade)
      return apiRequest<PagedModel<Vaga>>(`/vagas?${params.toString()}`)
    },
  })

  const matchingQuery = useQuery<MatchingVagaResponse>({
    queryKey: ['vaga-matching', matchingVaga?.id, minScore, isPreviewMode],
    enabled: Boolean(matchingVaga),
    queryFn: async () => {
      if (!matchingVaga) throw new Error('Vaga ausente')
      if (isPreviewMode) {
        return {
          vagaId: matchingVaga.id,
          tituloVaga: matchingVaga.titulo,
          colaboradoresDisponiveis: PREVIEW_COLABORADORES.filter((c) => c.status === 'DISPONIVEL').map(
            (c) => ({
              id: c.id,
              nome: c.nome,
              tipo: 'COLABORADOR',
              senioridade: c.senioridade,
              trilhaId: c.trilhaId,
              linguagensEmComum: c.linguagemIds.filter((id) => matchingVaga.linguagemIds.includes(id)),
              score: c.senioridade === matchingVaga.senioridade ? 92 : 68,
            }),
          ),
          candidatos: canViewCandidates
            ? [
                {
                  id: 'preview-cand-1',
                  nome: 'Camila Freitas',
                  tipo: 'CANDIDATO',
                  senioridade: matchingVaga.senioridade,
                  trilhaId: matchingVaga.trilhaId,
                  linguagensEmComum: matchingVaga.linguagemIds,
                  score: 88,
                },
              ]
            : [],
        }
      }
      return apiRequest<MatchingVagaResponse>(
        `/vagas/${matchingVaga.id}/matching?minScore=${minScore}`,
      )
    },
  })

  const empMap = new Map((refsQuery.data?.empresas ?? []).map((e) => [e.id, e.nomeFantasia]))
  const langMap = new Map((refsQuery.data?.linguagens ?? []).map((l) => [l.id, l.nome]))
  const rows = vagasQuery.data?.content ?? []
  const totalPages = vagasQuery.data?.page.totalPages ?? 1

  return (
    <div className="space-y-5">
      <Card className="p-4">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
          <div className="relative md:col-span-2">
            <Search
              className="w-3.5 h-3.5 text-ink-muted absolute left-3 top-1/2 -translate-y-1/2"
              strokeWidth={1.75}
            />
            <input
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Buscar vaga por título..."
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
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todos os status</option>
            {(Object.keys(STATUS_VAGA_LABELS) as StatusVaga[]).map((s) => (
              <option key={s} value={s}>
                {STATUS_VAGA_LABELS[s]}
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
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todas as senioridades</option>
            {(Object.keys(SENIORIDADE_LABELS) as Senioridade[]).map((s) => (
              <option key={s} value={s}>
                {SENIORIDADE_LABELS[s]}
              </option>
            ))}
          </select>
        </div>
      </Card>

      <Card>
        {vagasQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={Briefcase}
            title="Nenhuma vaga encontrada"
            description="Ajuste os filtros para listar outras posições."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Vaga / Cliente</th>
                  <th className="py-3 px-4 font-medium">Senioridade</th>
                  <th className="py-3 px-4 font-medium">Stack exigida</th>
                  <th className="py-3 px-4 font-medium">Abertura</th>
                  <th className="py-3 px-4 font-medium">Status</th>
                  <th className="py-3 px-5 font-medium text-right">Matching</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((v) => (
                  <tr key={v.id} className="hover:bg-canvas transition-colors">
                    <td className="py-3 px-5">
                      <p className="font-medium text-ink">{v.titulo}</p>
                      <p className="text-[12px] text-ink-muted">
                        {empMap.get(v.empresaId) ?? 'Cliente'} · {v.quantidadePosicoes} posição(ões)
                      </p>
                    </td>
                    <td className="py-3 px-4 text-ink-secondary">
                      {SENIORIDADE_LABELS[v.senioridade]}
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex flex-wrap gap-1">
                        {v.linguagemIds.map((id) => (
                          <Badge key={id} tone="neutral">
                            {langMap.get(id) ?? `#${id}`}
                          </Badge>
                        ))}
                      </div>
                    </td>
                    <td className="py-3 px-4 text-ink-secondary tabular-nums">
                      {formatDate(v.dataAbertura)}
                    </td>
                    <td className="py-3 px-4">
                      <Badge tone={VAGA_TONE[v.status]} dot>
                        {STATUS_VAGA_LABELS[v.status]}
                      </Badge>
                    </td>
                    <td className="py-3 px-5 text-right">
                      <Button variant="secondary" size="sm" onClick={() => setMatchingVaga(v)}>
                        <Target className="w-3.5 h-3.5" strokeWidth={1.75} />
                        Matching
                      </Button>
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
        open={Boolean(matchingVaga)}
        title={`Matching · ${matchingVaga?.titulo ?? ''}`}
        subtitle="Score ponderado: senioridade (30), trilha (25) e stack (45)."
        onClose={() => setMatchingVaga(null)}
      >
        <div className="space-y-5">
          <div className="space-y-1.5 rounded-[8px] border border-border-subtle bg-canvas p-3.5">
            <div className="flex items-center justify-between text-[12px]">
              <label htmlFor="min-score-slider" className="font-medium text-ink-secondary">
                Pontuação mínima
              </label>
              <span className="font-semibold text-ink tabular-nums">{minScore} pts</span>
            </div>
            <input
              id="min-score-slider"
              type="range"
              min={0}
              max={100}
              step={5}
              value={minScore}
              onChange={(e) => setMinScore(Number(e.target.value))}
              className="w-full accent-[var(--brand-primary)]"
            />
          </div>

          {matchingQuery.isLoading ? (
            <Skeleton className="h-24 w-full" />
          ) : (
            <>
              <div className="space-y-2">
                <h3 className="text-[13px] font-semibold text-ink">
                  Colaboradores disponíveis ({matchingQuery.data?.colaboradoresDisponiveis.length ?? 0})
                </h3>
                {(matchingQuery.data?.colaboradoresDisponiveis ?? []).length === 0 ? (
                  <p className="text-[12px] text-ink-muted">
                    Nenhum colaborador disponível acima de {minScore} pontos.
                  </p>
                ) : (
                  (matchingQuery.data?.colaboradoresDisponiveis ?? []).map((m) => (
                    <div
                      key={m.id}
                      className="rounded-[8px] border border-border-subtle bg-canvas p-3 flex items-center justify-between gap-3"
                    >
                      <div className="min-w-0">
                        <p className="text-[13px] font-medium text-ink truncate">{m.nome}</p>
                        <p className="text-[12px] text-ink-muted">
                          {SENIORIDADE_LABELS[m.senioridade]} ·{' '}
                          {m.linguagensEmComum.map((id) => langMap.get(id) ?? `#${id}`).join(', ') || 'Sem stack em comum'}
                        </p>
                      </div>
                      <Badge tone="available">{m.score} pts</Badge>
                    </div>
                  ))
                )}
              </div>

              <div className="space-y-2">
                <h3 className="text-[13px] font-semibold text-ink">
                  Candidatos compatíveis ({matchingQuery.data?.candidatos.length ?? 0})
                </h3>
                {!canViewCandidates ? (
                  <p className="text-[12px] text-ink-muted">
                    Dados de candidatos ficam ocultos para perfil VISUALIZADOR.
                  </p>
                ) : (matchingQuery.data?.candidatos ?? []).length === 0 ? (
                  <p className="text-[12px] text-ink-muted">
                    Nenhum candidato acima de {minScore} pontos.
                  </p>
                ) : (
                  (matchingQuery.data?.candidatos ?? []).map((m) => (
                    <div
                      key={m.id}
                      className="rounded-[8px] border border-border-subtle bg-canvas p-3 flex items-center justify-between gap-3"
                    >
                      <div className="min-w-0">
                        <p className="text-[13px] font-medium text-ink truncate">{m.nome}</p>
                        <p className="text-[12px] text-ink-muted">
                          {SENIORIDADE_LABELS[m.senioridade]} ·{' '}
                          {m.linguagensEmComum.map((id) => langMap.get(id) ?? `#${id}`).join(', ') || 'Sem stack em comum'}
                        </p>
                      </div>
                      <Badge tone="active">{m.score} pts</Badge>
                    </div>
                  ))
                )}
              </div>
            </>
          )}
        </div>
      </SlideOver>
    </div>
  )
}
