import { useEffect, useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { ExternalLink, Pencil, Plus, Search, Trash2, UserPlus } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_CANDIDATOS,
  PREVIEW_CANDIDATURAS,
  PREVIEW_CURSOS,
  PREVIEW_INSTITUICOES,
  PREVIEW_LINGUAGENS,
  PREVIEW_TRILHAS,
  PREVIEW_VAGAS,
} from '../lib/demoPreviewData'
import {
  ETAPA_PROCESSO_LABELS,
  SENIORIDADE_LABELS,
  STATUS_CANDIDATO_LABELS,
  formatDateTime,
} from '../lib/format'
import type {
  Candidato,
  CandidatoCreateRequest,
  Candidatura,
  CatalogoItem,
  Instituicao,
  PagedModel,
  Senioridade,
  StatusCandidato,
  Vaga,
} from '../types/api'
import { Avatar } from '../components/ui/Avatar'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Modal } from '../components/ui/Modal'
import { Skeleton } from '../components/ui/Skeleton'
import { SlideOver } from '../components/ui/SlideOver'

const STATUS_TONE: Record<StatusCandidato, BadgeTone> = {
  EM_ANALISE: 'neutral',
  ENTREVISTA: 'active',
  APROVADO: 'available',
  REPROVADO: 'conflict',
  CONTRATADO: 'accent',
}

function isSafeHttpsUrl(url: string | null | undefined): boolean {
  if (!url) return false
  try {
    const parsed = new URL(url)
    return parsed.protocol === 'https:' || parsed.protocol === 'http:'
  } catch {
    return false
  }
}

const EMPTY_FORM: CandidatoCreateRequest = {
  nome: '',
  email: '',
  telefone: '',
  linkedinUrl: '',
  senioridade: 'PLENO',
  status: 'EM_ANALISE',
  trilhaId: null,
  cursoId: null,
  instituicaoId: null,
  linguagemIds: [],
  observacoes: '',
}

export function CandidatosPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()

  const canWrite = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')
  const canDelete = hasRole('ADMIN', 'GESTOR')

  const [searchInput, setSearchInput] = useState('')
  const [nome, setNome] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)

  const [selected, setSelected] = useState<Candidato | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Candidato | null>(null)
  const [form, setForm] = useState<CandidatoCreateRequest>(EMPTY_FORM)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [deleting, setDeleting] = useState<Candidato | null>(null)
  const [deleteBusy, setDeleteBusy] = useState(false)

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setNome(searchInput.trim())
      setPage(0)
    }, 250)
    return () => window.clearTimeout(timer)
  }, [searchInput])

  const catalogsQuery = useQuery({
    queryKey: ['candidatos', 'catalogos', isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        return {
          trilhas: PREVIEW_TRILHAS,
          cursos: PREVIEW_CURSOS,
          instituicoes: PREVIEW_INSTITUICOES,
          linguagens: PREVIEW_LINGUAGENS,
          vagas: PREVIEW_VAGAS,
        }
      }
      const [trilhas, cursos, instituicoes, linguagens, vagas] = await Promise.all([
        apiRequest<PagedModel<CatalogoItem>>('/trilhas?page=0&size=100'),
        apiRequest<PagedModel<CatalogoItem>>('/cursos?page=0&size=100'),
        apiRequest<PagedModel<Instituicao>>('/instituicoes?page=0&size=100'),
        apiRequest<PagedModel<CatalogoItem>>('/linguagens?page=0&size=100'),
        apiRequest<PagedModel<Vaga>>('/vagas?page=0&size=100'),
      ])
      return {
        trilhas: trilhas.content,
        cursos: cursos.content,
        instituicoes: instituicoes.content,
        linguagens: linguagens.content,
        vagas: vagas.content,
      }
    },
  })

  const candidatosQuery = useQuery<PagedModel<Candidato>>({
    queryKey: ['candidatos', page, nome, statusFilter, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_CANDIDATOS.filter((c) => {
          if (nome && !c.nome.toLowerCase().includes(nome.toLowerCase())) return false
          if (statusFilter && c.status !== statusFilter) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 10, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '10' })
      if (nome) params.set('nome', nome)
      if (statusFilter) params.set('status', statusFilter)
      return apiRequest<PagedModel<Candidato>>(`/candidatos?${params.toString()}`)
    },
  })

  const candidaturasQuery = useQuery<Candidatura[]>({
    queryKey: ['candidato-candidaturas', selected?.id, isPreviewMode],
    enabled: Boolean(selected),
    queryFn: async () => {
      if (!selected) return []
      if (isPreviewMode) {
        return PREVIEW_CANDIDATURAS.filter((c) => c.candidatoId === selected.id)
      }
      const res = await apiRequest<PagedModel<Candidatura>>(
        `/candidaturas?page=0&size=20&candidatoId=${selected.id}`,
      )
      return res.content
    },
  })

  const trilhaMap = new Map((catalogsQuery.data?.trilhas ?? []).map((t) => [t.id, t.nome]))
  const cursoMap = new Map((catalogsQuery.data?.cursos ?? []).map((c) => [c.id, c.nome]))
  const instMap = new Map((catalogsQuery.data?.instituicoes ?? []).map((i) => [i.id, i.nome]))
  const langMap = new Map((catalogsQuery.data?.linguagens ?? []).map((l) => [l.id, l.nome]))
  const vagaMap = new Map((catalogsQuery.data?.vagas ?? []).map((v) => [v.id, v.titulo]))

  function openCreate() {
    setEditing(null)
    setForm(EMPTY_FORM)
    setFormError(null)
    setFormOpen(true)
  }

  function openEdit(candidato: Candidato) {
    setEditing(candidato)
    setForm({
      nome: candidato.nome,
      email: candidato.email,
      telefone: candidato.telefone ?? '',
      linkedinUrl: candidato.linkedinUrl ?? '',
      senioridade: candidato.senioridade,
      status: candidato.status,
      trilhaId: candidato.trilhaId,
      cursoId: candidato.cursoId,
      instituicaoId: candidato.instituicaoId,
      linguagemIds: candidato.linguagemIds,
      observacoes: candidato.observacoes ?? '',
    })
    setFormError(null)
    setFormOpen(true)
  }

  function toggleLinguagem(id: number) {
    setForm((prev) => {
      const current = prev.linguagemIds ?? []
      const next = current.includes(id) ? current.filter((x) => x !== id) : [...current, id]
      return { ...prev, linguagemIds: next }
    })
  }

  async function refreshAll() {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['candidatos'] }),
      queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
    ])
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setFormError(null)
    setSaving(true)
    const payload: CandidatoCreateRequest = {
      ...form,
      nome: form.nome.trim(),
      email: form.email.trim(),
      telefone: form.telefone?.trim() || null,
      linkedinUrl: form.linkedinUrl?.trim() || null,
      observacoes: form.observacoes?.trim() || null,
    }
    try {
      if (!isPreviewMode) {
        if (editing) {
          await apiRequest<Candidato>(`/candidatos/${editing.id}`, {
            method: 'PUT',
            body: payload,
          })
        } else {
          await apiRequest<Candidato>('/candidatos', {
            method: 'POST',
            body: payload,
          })
        }
        await refreshAll()
      }
      setFormOpen(false)
      if (editing && selected?.id === editing.id) {
        setSelected(null)
      }
      notify({
        tone: 'success',
        title: editing ? 'Candidato atualizado' : 'Candidato cadastrado',
        description: `${payload.nome} salvo com sucesso.`,
      })
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Erro ao salvar candidato.')
    } finally {
      setSaving(false)
    }
  }

  async function handleConfirmDelete() {
    if (!deleting) return
    setDeleteBusy(true)
    try {
      if (!isPreviewMode) {
        await apiRequest(`/candidatos/${deleting.id}`, { method: 'DELETE' })
        await refreshAll()
      }
      if (selected?.id === deleting.id) {
        setSelected(null)
      }
      notify({
        tone: 'success',
        title: 'Candidato excluído',
        description: `${deleting.nome} removido logicamente.`,
      })
      setDeleting(null)
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Não foi possível excluir',
        description: error instanceof Error ? error.message : 'Erro inesperado ao excluir candidato.',
      })
    } finally {
      setDeleteBusy(false)
    }
  }

  const rows = candidatosQuery.data?.content ?? []
  const totalPages = candidatosQuery.data?.page.totalPages ?? 1

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3 flex-1 min-w-[260px]">
          <div className="relative flex-1 max-w-[340px]">
            <Search
              className="w-3.5 h-3.5 text-ink-muted absolute left-3 top-1/2 -translate-y-1/2"
              strokeWidth={1.75}
            />
            <input
              id="cand-filter-nome"
              name="nome"
              aria-label="Buscar candidato por nome"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Buscar candidato por nome..."
              className="w-full h-9 pl-8 pr-3 rounded-[6px] bg-surface border border-border-subtle text-[13px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand"
            />
          </div>
          <select
            id="cand-filter-status"
            name="status"
            aria-label="Filtrar por status"
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-surface border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todos os status</option>
            {(Object.keys(STATUS_CANDIDATO_LABELS) as StatusCandidato[]).map((s) => (
              <option key={s} value={s}>
                {STATUS_CANDIDATO_LABELS[s]}
              </option>
            ))}
          </select>
        </div>

        {canWrite && (
          <Button variant="primary" size="sm" onClick={openCreate}>
            <Plus className="w-3.5 h-3.5" strokeWidth={1.75} />
            Novo candidato
          </Button>
        )}
      </div>

      <Card>
        {candidatosQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={UserPlus}
            title="Nenhum candidato encontrado"
            description="Ajuste os filtros ou cadastre um novo talento no banco."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Candidato</th>
                  <th className="py-3 px-4 font-medium">Senioridade / Trilha</th>
                  <th className="py-3 px-4 font-medium">Tecnologias</th>
                  <th className="py-3 px-4 font-medium">Status</th>
                  {canWrite && <th className="py-3 px-5 font-medium text-right">Ações</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((cand) => (
                  <tr
                    key={cand.id}
                    onClick={() => setSelected(cand)}
                    className="hover:bg-canvas transition-colors cursor-pointer"
                  >
                    <td className="py-3 px-5">
                      <div className="flex items-center gap-3 min-w-[200px]">
                        <Avatar name={cand.nome} size="sm" />
                        <div className="min-w-0">
                          <p className="font-medium text-ink truncate">{cand.nome}</p>
                          <p className="text-[12px] text-ink-muted truncate">{cand.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <p className="text-ink">{SENIORIDADE_LABELS[cand.senioridade]}</p>
                      <p className="text-[12px] text-ink-muted">
                        {cand.trilhaId ? (trilhaMap.get(cand.trilhaId) ?? `#${cand.trilhaId}`) : 'Sem trilha'}
                      </p>
                    </td>
                    <td className="py-3 px-4">
                      <div className="flex flex-wrap gap-1">
                        {cand.linguagemIds.slice(0, 3).map((id) => (
                          <Badge key={id} tone="neutral">
                            {langMap.get(id) ?? `#${id}`}
                          </Badge>
                        ))}
                        {cand.linguagemIds.length > 3 && (
                          <Badge tone="neutral">+{cand.linguagemIds.length - 3}</Badge>
                        )}
                      </div>
                    </td>
                    <td className="py-3 px-4">
                      <Badge tone={STATUS_TONE[cand.status]} dot>
                        {STATUS_CANDIDATO_LABELS[cand.status]}
                      </Badge>
                    </td>
                    {canWrite && (
                      <td className="py-3 px-5" onClick={(e) => e.stopPropagation()}>
                        <div className="flex items-center justify-end gap-1">
                          <Button
                            variant="ghost"
                            size="sm"
                            title="Editar candidato"
                            onClick={() => openEdit(cand)}
                          >
                            <Pencil className="w-3.5 h-3.5 text-ink-secondary" strokeWidth={1.75} />
                          </Button>
                          {canDelete && (
                            <Button
                              variant="ghost"
                              size="sm"
                              title="Excluir candidato"
                              onClick={() => setDeleting(cand)}
                            >
                              <Trash2 className="w-3.5 h-3.5 text-state-conflict" strokeWidth={1.75} />
                            </Button>
                          )}
                        </div>
                      </td>
                    )}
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

      {/* Detail SlideOver */}
      <SlideOver
        open={Boolean(selected)}
        title={selected?.nome ?? ''}
        subtitle={selected?.email}
        onClose={() => setSelected(null)}
      >
        {selected && (
          <div className="space-y-5">
            <div className="flex items-center justify-between gap-3">
              <Badge tone={STATUS_TONE[selected.status]} dot>
                {STATUS_CANDIDATO_LABELS[selected.status]}
              </Badge>
              {canWrite && (
                <Button variant="secondary" size="sm" onClick={() => openEdit(selected)}>
                  <Pencil className="w-3.5 h-3.5" strokeWidth={1.75} />
                  Editar
                </Button>
              )}
            </div>

            <div className="grid grid-cols-2 gap-3 text-[13px] rounded-[8px] border border-border-subtle bg-canvas p-4">
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Senioridade</p>
                <p className="font-medium text-ink">{SENIORIDADE_LABELS[selected.senioridade]}</p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Trilha</p>
                <p className="font-medium text-ink">
                  {selected.trilhaId ? (trilhaMap.get(selected.trilhaId) ?? `#${selected.trilhaId}`) : '—'}
                </p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Telefone</p>
                <p className="font-medium text-ink tabular-nums">{selected.telefone || '—'}</p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">LinkedIn</p>
                {isSafeHttpsUrl(selected.linkedinUrl) ? (
                  <a
                    href={selected.linkedinUrl!}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1 text-brand hover:underline font-medium"
                  >
                    Abrir perfil
                    <ExternalLink className="w-3 h-3" strokeWidth={1.75} />
                  </a>
                ) : (
                  <p className="font-medium text-ink">—</p>
                )}
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Curso</p>
                <p className="font-medium text-ink">
                  {selected.cursoId ? (cursoMap.get(selected.cursoId) ?? `#${selected.cursoId}`) : '—'}
                </p>
              </div>
              <div>
                <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Instituição</p>
                <p className="font-medium text-ink">
                  {selected.instituicaoId
                    ? (instMap.get(selected.instituicaoId) ?? `#${selected.instituicaoId}`)
                    : '—'}
                </p>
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
                      {langMap.get(id) ?? `#${id}`}
                    </Badge>
                  ))
                )}
              </div>
            </div>

            {selected.observacoes && (
              <div>
                <h3 className="text-[13px] font-semibold text-ink mb-1.5">Observações</h3>
                <p className="text-[13px] text-ink-secondary whitespace-pre-line rounded-[8px] border border-border-subtle bg-canvas p-3">
                  {selected.observacoes}
                </p>
              </div>
            )}

            <div>
              <h3 className="text-[13px] font-semibold text-ink mb-2">Candidaturas</h3>
              {candidaturasQuery.isLoading ? (
                <Skeleton className="h-14 w-full" />
              ) : (candidaturasQuery.data ?? []).length === 0 ? (
                <p className="text-[12px] text-ink-muted">
                  Nenhuma candidatura registrada para este candidato.
                </p>
              ) : (
                <div className="space-y-2">
                  {(candidaturasQuery.data ?? []).map((item) => (
                    <div
                      key={item.id}
                      className="rounded-[8px] border border-border-subtle bg-canvas p-3 text-[12px] space-y-1"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <p className="font-medium text-ink truncate">
                          {vagaMap.get(item.vagaId) ?? item.vagaId}
                        </p>
                        <Badge tone="active">{ETAPA_PROCESSO_LABELS[item.etapa]}</Badge>
                      </div>
                      <p className="text-ink-subtle tabular-nums">
                        {formatDateTime(item.dataCandidatura)}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </SlideOver>

      {/* Create/Edit Modal */}
      <Modal
        open={formOpen}
        title={editing ? 'Editar candidato' : 'Novo candidato'}
        description="Dados pessoais não são incluídos nos embeddings vetoriais (minimização LGPD)."
        onClose={() => setFormOpen(false)}
        maxWidthClassName="max-w-[640px]"
      >
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="cand-nome" className="text-[12px] font-medium text-ink-secondary">Nome completo</label>
              <input
                id="cand-nome"
                name="nome"
                required
                maxLength={120}
                value={form.nome}
                onChange={(e) => setForm((f) => ({ ...f, nome: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-email" className="text-[12px] font-medium text-ink-secondary">E-mail</label>
              <input
                id="cand-email"
                name="email"
                required
                type="email"
                maxLength={150}
                value={form.email}
                onChange={(e) => setForm((f) => ({ ...f, email: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-telefone" className="text-[12px] font-medium text-ink-secondary">Telefone</label>
              <input
                id="cand-telefone"
                name="telefone"
                maxLength={20}
                value={form.telefone ?? ''}
                onChange={(e) => setForm((f) => ({ ...f, telefone: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-linkedin" className="text-[12px] font-medium text-ink-secondary">LinkedIn (URL)</label>
              <input
                id="cand-linkedin"
                name="linkedinUrl"
                maxLength={255}
                value={form.linkedinUrl ?? ''}
                onChange={(e) => setForm((f) => ({ ...f, linkedinUrl: e.target.value }))}
                placeholder="https://linkedin.com/in/..."
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-senioridade" className="text-[12px] font-medium text-ink-secondary">Senioridade</label>
              <select
                id="cand-senioridade"
                name="senioridade"
                value={form.senioridade}
                onChange={(e) => setForm((f) => ({ ...f, senioridade: e.target.value as Senioridade }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                {(Object.keys(SENIORIDADE_LABELS) as Senioridade[]).map((s) => (
                  <option key={s} value={s}>
                    {SENIORIDADE_LABELS[s]}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-status" className="text-[12px] font-medium text-ink-secondary">Status</label>
              <select
                id="cand-status"
                name="status"
                value={form.status ?? 'EM_ANALISE'}
                onChange={(e) => setForm((f) => ({ ...f, status: e.target.value as StatusCandidato }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                {(Object.keys(STATUS_CANDIDATO_LABELS) as StatusCandidato[]).map((s) => (
                  <option key={s} value={s}>
                    {STATUS_CANDIDATO_LABELS[s]}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-trilha" className="text-[12px] font-medium text-ink-secondary">Trilha</label>
              <select
                id="cand-trilha"
                name="trilhaId"
                value={form.trilhaId ?? ''}
                onChange={(e) =>
                  setForm((f) => ({ ...f, trilhaId: e.target.value ? Number(e.target.value) : null }))
                }
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                <option value="">Sem trilha</option>
                {(catalogsQuery.data?.trilhas ?? []).map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.nome}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="cand-curso" className="text-[12px] font-medium text-ink-secondary">Curso</label>
              <select
                id="cand-curso"
                name="cursoId"
                value={form.cursoId ?? ''}
                onChange={(e) =>
                  setForm((f) => ({ ...f, cursoId: e.target.value ? Number(e.target.value) : null }))
                }
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                <option value="">Não informado</option>
                {(catalogsQuery.data?.cursos ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nome}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1 sm:col-span-2">
              <label htmlFor="cand-instituicao" className="text-[12px] font-medium text-ink-secondary">Instituição</label>
              <select
                id="cand-instituicao"
                name="instituicaoId"
                value={form.instituicaoId ?? ''}
                onChange={(e) =>
                  setForm((f) => ({
                    ...f,
                    instituicaoId: e.target.value ? Number(e.target.value) : null,
                  }))
                }
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                <option value="">Não informada</option>
                {(catalogsQuery.data?.instituicoes ?? []).map((i) => (
                  <option key={i.id} value={i.id}>
                    {i.nome}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="space-y-1.5">
            <p id="cand-linguagens-label" className="text-[12px] font-medium text-ink-secondary">Linguagens / Stack</p>
            <div role="group" aria-labelledby="cand-linguagens-label" className="flex flex-wrap gap-1.5">
              {(catalogsQuery.data?.linguagens ?? []).map((lang) => {
                const active = (form.linguagemIds ?? []).includes(lang.id)
                return (
                  <button
                    key={lang.id}
                    type="button"
                    onClick={() => toggleLinguagem(lang.id)}
                    className={`px-2.5 py-1 rounded-[6px] text-[12px] font-medium border transition-colors ${
                      active
                        ? 'bg-brand text-white border-brand'
                        : 'bg-canvas text-ink-secondary border-border-subtle hover:border-border-strong'
                    }`}
                  >
                    {lang.nome}
                  </button>
                )
              })}
            </div>
          </div>

          <div className="space-y-1">
            <label htmlFor="cand-observacoes" className="text-[12px] font-medium text-ink-secondary">Observações</label>
            <textarea
              id="cand-observacoes"
              name="observacoes"
              rows={2}
              value={form.observacoes ?? ''}
              onChange={(e) => setForm((f) => ({ ...f, observacoes: e.target.value }))}
              className="w-full px-2.5 py-2 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink resize-none"
            />
          </div>

          {formError && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {formError}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button variant="secondary" onClick={() => setFormOpen(false)} disabled={saving}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Salvando...' : editing ? 'Salvar alterações' : 'Cadastrar candidato'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Delete confirmation */}
      <Modal
        open={Boolean(deleting)}
        title="Excluir candidato"
        onClose={() => setDeleting(null)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setDeleting(null)} disabled={deleteBusy}>
              Cancelar
            </Button>
            <Button variant="danger" onClick={handleConfirmDelete} disabled={deleteBusy}>
              {deleteBusy ? 'Excluindo...' : 'Excluir'}
            </Button>
          </>
        }
      >
        <p className="text-[13px] text-ink-secondary">
          Confirma a exclusão lógica de <strong>{deleting?.nome}</strong>? O histórico de auditoria
          permanecerá preservado.
        </p>
      </Modal>
    </div>
  )
}
