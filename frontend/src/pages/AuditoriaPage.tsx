import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { FileSearch, RefreshCw } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { apiRequest } from '../lib/api'
import { PREVIEW_AUDITORIA, PREVIEW_USUARIOS } from '../lib/demoPreviewData'
import { ACAO_AUDITORIA_LABELS, formatDateTime } from '../lib/format'
import type { AcaoAuditoria, AuditoriaEvento, PagedModel, UsuarioMe } from '../types/api'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Skeleton } from '../components/ui/Skeleton'

const RECURSOS_PRESETS = [
  'AUTH',
  'SEGURANCA',
  'USUARIO',
  'EMPRESA',
  'CANDIDATO',
  'COLABORADOR',
  'ALOCACAO',
  'VAGA',
  'CANDIDATURA',
  'AI_RAG',
  'AI_TOOL',
  'AI_VECTOR_STORE',
  'AI_SIMULACAO',
]

const ACAO_TONE: Record<AcaoAuditoria, BadgeTone> = {
  LOGIN_SUCESSO: 'available',
  LOGIN_FALHA: 'conflict',
  TOKEN_REFRESH: 'neutral',
  LOGOUT: 'neutral',
  CRIAR: 'available',
  ATUALIZAR: 'active',
  EXCLUIR: 'conflict',
  ALTERAR_SENHA: 'partial',
  ALTERAR_STATUS: 'partial',
  ENCERRAR: 'partial',
  CONSULTAR_IA: 'accent',
  REINDEXAR_IA: 'accent',
  EXECUTAR_FERRAMENTA_IA: 'active',
  ACESSO_NEGADO: 'conflict',
  REUSO_REFRESH_TOKEN: 'conflict',
}

export function AuditoriaPage() {
  const { isPreviewMode } = useAuth()

  const [recursoFilter, setRecursoFilter] = useState('')
  const [acaoFilter, setAcaoFilter] = useState('')
  const [usuarioFilter, setUsuarioFilter] = useState('')
  const [page, setPage] = useState(0)

  const usuariosQuery = useQuery<UsuarioMe[]>({
    queryKey: ['auditoria', 'usuarios', isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) return PREVIEW_USUARIOS
      const res = await apiRequest<PagedModel<UsuarioMe>>('/auth/usuarios?page=0&size=100')
      return res.content
    },
  })

  const auditoriaQuery = useQuery<PagedModel<AuditoriaEvento>>({
    queryKey: ['auditoria', page, recursoFilter, acaoFilter, usuarioFilter, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_AUDITORIA.filter((e) => {
          if (recursoFilter && e.recurso.toUpperCase() !== recursoFilter.toUpperCase()) return false
          if (acaoFilter && e.acao !== acaoFilter) return false
          if (usuarioFilter && e.usuarioId !== usuarioFilter) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 20, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '20' })
      if (recursoFilter) params.set('recurso', recursoFilter)
      if (acaoFilter) params.set('acao', acaoFilter)
      if (usuarioFilter) params.set('usuarioId', usuarioFilter)
      return apiRequest<PagedModel<AuditoriaEvento>>(`/auditoria?${params.toString()}`)
    },
  })

  const userMap = new Map((usuariosQuery.data ?? []).map((u) => [u.id, u]))
  const rows = auditoriaQuery.data?.content ?? []
  const totalPages = auditoriaQuery.data?.page.totalPages ?? 1

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-[13px] text-ink-muted">
          Trilha imutável de auditoria LGPD (acessos, mutações, RAG e Tool Calling). Somente leitura.
        </p>
        <Button
          variant="secondary"
          size="sm"
          onClick={() => void auditoriaQuery.refetch()}
          disabled={auditoriaQuery.isFetching}
        >
          <RefreshCw
            className={`w-3.5 h-3.5 ${auditoriaQuery.isFetching ? 'animate-spin' : ''}`}
            strokeWidth={1.75}
          />
          Atualizar
        </Button>
      </div>

      <Card className="p-4">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <select
            aria-label="Filtrar por recurso"
            value={recursoFilter}
            onChange={(e) => {
              setRecursoFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todos os recursos</option>
            {RECURSOS_PRESETS.map((r) => (
              <option key={r} value={r}>
                {r}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por ação"
            value={acaoFilter}
            onChange={(e) => {
              setAcaoFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todas as ações</option>
            {(Object.keys(ACAO_AUDITORIA_LABELS) as AcaoAuditoria[]).map((a) => (
              <option key={a} value={a}>
                {ACAO_AUDITORIA_LABELS[a]}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por usuário"
            value={usuarioFilter}
            onChange={(e) => {
              setUsuarioFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todos os usuários</option>
            {(usuariosQuery.data ?? []).map((u) => (
              <option key={u.id} value={u.id}>
                {u.nome} ({u.email})
              </option>
            ))}
          </select>
        </div>
      </Card>

      <Card>
        {auditoriaQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={FileSearch}
            title="Nenhum evento encontrado"
            description="Ajuste os filtros de recurso, ação ou usuário."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Data / Hora</th>
                  <th className="py-3 px-4 font-medium">Ação</th>
                  <th className="py-3 px-4 font-medium">Recurso</th>
                  <th className="py-3 px-4 font-medium">Usuário</th>
                  <th className="py-3 px-4 font-medium">IP</th>
                  <th className="py-3 px-5 font-medium">Detalhe</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[12px]">
                {rows.map((ev) => {
                  const user = ev.usuarioId ? userMap.get(ev.usuarioId) : undefined
                  return (
                    <tr key={ev.id} className="hover:bg-canvas transition-colors">
                      <td className="py-3 px-5 text-ink-secondary tabular-nums whitespace-nowrap">
                        {formatDateTime(ev.dataEvento)}
                      </td>
                      <td className="py-3 px-4">
                        <Badge tone={ACAO_TONE[ev.acao]}>
                          {ACAO_AUDITORIA_LABELS[ev.acao] ?? ev.acao}
                        </Badge>
                      </td>
                      <td className="py-3 px-4">
                        <p className="font-medium text-ink">{ev.recurso}</p>
                        {ev.recursoId && (
                          <p className="text-[11px] text-ink-subtle font-mono truncate max-w-[140px]">
                            {ev.recursoId}
                          </p>
                        )}
                      </td>
                      <td className="py-3 px-4">
                        {user ? (
                          <div>
                            <p className="font-medium text-ink">{user.nome}</p>
                            <p className="text-[11px] text-ink-muted">{user.perfil}</p>
                          </div>
                        ) : (
                          <span className="text-ink-subtle font-mono">
                            {ev.usuarioId ? `${ev.usuarioId.slice(0, 8)}...` : 'sistema'}
                          </span>
                        )}
                      </td>
                      <td className="py-3 px-4 text-ink-secondary font-mono whitespace-nowrap">
                        {ev.ipOrigem || '—'}
                      </td>
                      <td className="py-3 px-5 text-ink-secondary max-w-[320px]">
                        {ev.detalhe || '—'}
                      </td>
                    </tr>
                  )
                })}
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
    </div>
  )
}
