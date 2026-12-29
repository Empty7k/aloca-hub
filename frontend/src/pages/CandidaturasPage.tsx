import { useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowRightLeft, GitBranch, Plus, Trash2 } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_CANDIDATOS,
  PREVIEW_CANDIDATURAS,
  PREVIEW_VAGAS,
} from '../lib/demoPreviewData'
import { ETAPA_PROCESSO_LABELS, formatDateTime } from '../lib/format'
import type {
  AtualizarEtapaCandidaturaRequest,
  Candidato,
  Candidatura,
  CandidaturaCreateRequest,
  EtapaProcessoSeletivo,
  PagedModel,
  Vaga,
} from '../types/api'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Modal } from '../components/ui/Modal'
import { Skeleton } from '../components/ui/Skeleton'

const ETAPA_TONE: Record<EtapaProcessoSeletivo, BadgeTone> = {
  TRIAGEM: 'neutral',
  ENTREVISTA_RH: 'active',
  TESTE_TECNICO: 'active',
  ENTREVISTA_TECNICA: 'active',
  PROPOSTA: 'partial',
  APROVADO: 'available',
  REPROVADO: 'conflict',
  DESISTENTE: 'conflict',
}

export function CandidaturasPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()

  const canWrite = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')
  const canDelete = hasRole('ADMIN', 'GESTOR')

  const [vagaFilter, setVagaFilter] = useState('')
  const [candidatoFilter, setCandidatoFilter] = useState('')
  const [etapaFilter, setEtapaFilter] = useState('')
  const [page, setPage] = useState(0)

  // Create modal
  const [createOpen, setCreateOpen] = useState(false)
  const [newVagaId, setNewVagaId] = useState('')
  const [newCandidatoId, setNewCandidatoId] = useState('')
  const [newObs, setNewObs] = useState('')
  const [createError, setCreateError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  // Stage modal
  const [stageTarget, setStageTarget] = useState<Candidatura | null>(null)
  const [nextEtapa, setNextEtapa] = useState<EtapaProcessoSeletivo>('TRIAGEM')
  const [nextObs, setNextObs] = useState('')
  const [stageError, setStageError] = useState<string | null>(null)

  // Delete modal
  const [deleting, setDeleting] = useState<Candidatura | null>(null)
  const [deleteBusy, setDeleteBusy] = useState(false)

  const refsQuery = useQuery({
    queryKey: ['candidaturas', 'refs', isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        return { vagas: PREVIEW_VAGAS, candidatos: PREVIEW_CANDIDATOS }
      }
      const [vagas, candidatos] = await Promise.all([
        apiRequest<PagedModel<Vaga>>('/vagas?page=0&size=100'),
        apiRequest<PagedModel<Candidato>>('/candidatos?page=0&size=100'),
      ])
      return { vagas: vagas.content, candidatos: candidatos.content }
    },
  })

  const candidaturasQuery = useQuery<PagedModel<Candidatura>>({
    queryKey: ['candidaturas', page, vagaFilter, candidatoFilter, etapaFilter, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_CANDIDATURAS.filter((c) => {
          if (vagaFilter && c.vagaId !== vagaFilter) return false
          if (candidatoFilter && c.candidatoId !== candidatoFilter) return false
          if (etapaFilter && c.etapa !== etapaFilter) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 10, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '10' })
      if (vagaFilter) params.set('vagaId', vagaFilter)
      if (candidatoFilter) params.set('candidatoId', candidatoFilter)
      if (etapaFilter) params.set('etapa', etapaFilter)
      return apiRequest<PagedModel<Candidatura>>(`/candidaturas?${params.toString()}`)
    },
  })

  const vagaMap = new Map((refsQuery.data?.vagas ?? []).map((v) => [v.id, v.titulo]))
  const candMap = new Map((refsQuery.data?.candidatos ?? []).map((c) => [c.id, c.nome]))
  const rows = candidaturasQuery.data?.content ?? []
  const totalPages = candidaturasQuery.data?.page.totalPages ?? 1

  async function refreshAll() {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['candidaturas'] }),
      queryClient.invalidateQueries({ queryKey: ['candidatos'] }),
      queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
    ])
  }

  function openCreate() {
    setCreateError(null)
    setNewObs('')
    if (!newVagaId && refsQuery.data?.vagas.length) setNewVagaId(refsQuery.data.vagas[0].id)
    if (!newCandidatoId && refsQuery.data?.candidatos.length) {
      setNewCandidatoId(refsQuery.data.candidatos[0].id)
    }
    setCreateOpen(true)
  }

  function openStageModal(candidatura: Candidatura) {
    setStageTarget(candidatura)
    setNextEtapa(candidatura.etapa)
    setNextObs(candidatura.observacoes ?? '')
    setStageError(null)
  }

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    if (!newVagaId || !newCandidatoId) {
      setCreateError('Selecione a vaga e o candidato.')
      return
    }
    setCreateError(null)
    setSaving(true)
    try {
      if (!isPreviewMode) {
        const body: CandidaturaCreateRequest = {
          vagaId: newVagaId,
          candidatoId: newCandidatoId,
          observacoes: newObs.trim() || null,
        }
        await apiRequest('/candidaturas', { method: 'POST', body })
        await refreshAll()
      }
      setCreateOpen(false)
      notify({
        tone: 'success',
        title: 'Candidatura registrada',
        description: 'Candidato vinculado à vaga com etapa inicial TRIAGEM.',
      })
    } catch (error) {
      setCreateError(error instanceof Error ? error.message : 'Erro ao registrar candidatura.')
    } finally {
      setSaving(false)
    }
  }

  async function handleUpdateStage(event: FormEvent) {
    event.preventDefault()
    if (!stageTarget) return
    setStageError(null)
    setSaving(true)
    try {
      if (!isPreviewMode) {
        const body: AtualizarEtapaCandidaturaRequest = {
          etapa: nextEtapa,
          observacoes: nextObs.trim() || null,
        }
        await apiRequest(`/candidaturas/${stageTarget.id}/etapa`, {
          method: 'PATCH',
          body,
        })
        await refreshAll()
      }
      setStageTarget(null)
      notify({
        tone: 'success',
        title: 'Etapa atualizada',
        description: `Candidatura movida para ${ETAPA_PROCESSO_LABELS[nextEtapa]}.`,
      })
    } catch (error) {
      setStageError(error instanceof Error ? error.message : 'Erro ao atualizar etapa.')
    } finally {
      setSaving(false)
    }
  }

  async function handleDelete() {
    if (!deleting) return
    setDeleteBusy(true)
    try {
      if (!isPreviewMode) {
        await apiRequest(`/candidaturas/${deleting.id}`, { method: 'DELETE' })
        await refreshAll()
      }
      setDeleting(null)
      notify({ tone: 'success', title: 'Candidatura excluída', description: 'Registro removido logicamente.' })
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Falha ao excluir',
        description: error instanceof Error ? error.message : 'Erro inesperado.',
      })
    } finally {
      setDeleteBusy(false)
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-[13px] text-ink-muted">
          Acompanhe etapas do processo seletivo com sincronização automática do status do candidato.
        </p>
        {canWrite && (
          <Button variant="primary" size="sm" onClick={openCreate}>
            <Plus className="w-3.5 h-3.5" strokeWidth={1.75} />
            Nova candidatura
          </Button>
        )}
      </div>

      <Card className="p-4">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <select
            id="candt-filter-vaga"
            name="vagaId"
            aria-label="Filtrar por vaga"
            value={vagaFilter}
            onChange={(e) => {
              setVagaFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todas as vagas</option>
            {(refsQuery.data?.vagas ?? []).map((v) => (
              <option key={v.id} value={v.id}>
                {v.titulo}
              </option>
            ))}
          </select>

          <select
            id="candt-filter-candidato"
            name="candidatoId"
            aria-label="Filtrar por candidato"
            value={candidatoFilter}
            onChange={(e) => {
              setCandidatoFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todos os candidatos</option>
            {(refsQuery.data?.candidatos ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
              </option>
            ))}
          </select>

          <select
            id="candt-filter-etapa"
            name="etapa"
            aria-label="Filtrar por etapa"
            value={etapaFilter}
            onChange={(e) => {
              setEtapaFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todas as etapas</option>
            {(Object.keys(ETAPA_PROCESSO_LABELS) as EtapaProcessoSeletivo[]).map((etapa) => (
              <option key={etapa} value={etapa}>
                {ETAPA_PROCESSO_LABELS[etapa]}
              </option>
            ))}
          </select>
        </div>
      </Card>

      <Card>
        {candidaturasQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={GitBranch}
            title="Nenhuma candidatura encontrada"
            description="Vincule um candidato a uma vaga para acompanhar o processo seletivo."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Candidato</th>
                  <th className="py-3 px-4 font-medium">Vaga</th>
                  <th className="py-3 px-4 font-medium">Etapa</th>
                  <th className="py-3 px-4 font-medium">Data</th>
                  <th className="py-3 px-4 font-medium">Observações</th>
                  {canWrite && <th className="py-3 px-5 font-medium text-right">Ações</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((item) => (
                  <tr key={item.id} className="hover:bg-canvas transition-colors">
                    <td className="py-3 px-5 font-medium text-ink">
                      {candMap.get(item.candidatoId) ?? item.candidatoId}
                    </td>
                    <td className="py-3 px-4 text-ink-secondary">
                      {vagaMap.get(item.vagaId) ?? item.vagaId}
                    </td>
                    <td className="py-3 px-4">
                      <Badge tone={ETAPA_TONE[item.etapa]} dot>
                        {ETAPA_PROCESSO_LABELS[item.etapa]}
                      </Badge>
                    </td>
                    <td className="py-3 px-4 text-ink-secondary tabular-nums whitespace-nowrap">
                      {formatDateTime(item.dataCandidatura)}
                    </td>
                    <td className="py-3 px-4 text-ink-muted max-w-[260px] truncate">
                      {item.observacoes || '—'}
                    </td>
                    {canWrite && (
                      <td className="py-3 px-5">
                        <div className="flex items-center justify-end gap-1">
                          <Button
                            variant="secondary"
                            size="sm"
                            onClick={() => openStageModal(item)}
                          >
                            <ArrowRightLeft className="w-3.5 h-3.5" strokeWidth={1.75} />
                            Etapa
                          </Button>
                          {canDelete && (
                            <Button
                              variant="ghost"
                              size="sm"
                              title="Excluir candidatura"
                              onClick={() => setDeleting(item)}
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

      {/* Create Modal */}
      <Modal
        open={createOpen}
        title="Nova candidatura"
        description="A candidatura inicia automaticamente na etapa TRIAGEM."
        onClose={() => setCreateOpen(false)}
      >
        <form onSubmit={handleCreate} className="space-y-3.5">
          <div className="space-y-1">
            <label htmlFor="candt-vaga" className="text-[12px] font-medium text-ink-secondary">Vaga</label>
            <select
              id="candt-vaga"
              name="vagaId"
              value={newVagaId}
              onChange={(e) => setNewVagaId(e.target.value)}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            >
              {(refsQuery.data?.vagas ?? []).map((v) => (
                <option key={v.id} value={v.id}>
                  {v.titulo}
                </option>
              ))}
            </select>
          </div>
          <div className="space-y-1">
            <label htmlFor="candt-candidato" className="text-[12px] font-medium text-ink-secondary">Candidato</label>
            <select
              id="candt-candidato"
              name="candidatoId"
              value={newCandidatoId}
              onChange={(e) => setNewCandidatoId(e.target.value)}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            >
              {(refsQuery.data?.candidatos ?? []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nome}
                </option>
              ))}
            </select>
          </div>
          <div className="space-y-1">
            <label htmlFor="candt-obs" className="text-[12px] font-medium text-ink-secondary">Observações</label>
            <textarea
              id="candt-obs"
              name="observacoes"
              rows={2}
              value={newObs}
              onChange={(e) => setNewObs(e.target.value)}
              className="w-full px-2.5 py-2 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink resize-none"
            />
          </div>
          {createError && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {createError}
            </p>
          )}
          <div className="flex justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button variant="secondary" onClick={() => setCreateOpen(false)} disabled={saving}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Salvando...' : 'Registrar candidatura'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Update Stage Modal */}
      <Modal
        open={Boolean(stageTarget)}
        title="Atualizar etapa da candidatura"
        description="O status do candidato é sincronizado automaticamente pelo backend."
        onClose={() => setStageTarget(null)}
      >
        <form onSubmit={handleUpdateStage} className="space-y-3.5">
          {stageTarget && (
            <p className="text-[13px] text-ink-secondary">
              <strong>{candMap.get(stageTarget.candidatoId) ?? stageTarget.candidatoId}</strong> →{' '}
              <strong>{vagaMap.get(stageTarget.vagaId) ?? stageTarget.vagaId}</strong>
            </p>
          )}
          <div className="space-y-1">
            <label htmlFor="stage-select" className="text-[12px] font-medium text-ink-secondary">
              Nova etapa
            </label>
            <select
              id="stage-select"
              name="etapa"
              value={nextEtapa}
              onChange={(e) => setNextEtapa(e.target.value as EtapaProcessoSeletivo)}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            >
              {(Object.keys(ETAPA_PROCESSO_LABELS) as EtapaProcessoSeletivo[]).map((etapa) => (
                <option key={etapa} value={etapa}>
                  {ETAPA_PROCESSO_LABELS[etapa]}
                </option>
              ))}
            </select>
          </div>
          <div className="space-y-1">
            <label htmlFor="stage-obs" className="text-[12px] font-medium text-ink-secondary">Observações</label>
            <textarea
              id="stage-obs"
              name="observacoes"
              rows={2}
              value={nextObs}
              onChange={(e) => setNextObs(e.target.value)}
              className="w-full px-2.5 py-2 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink resize-none"
            />
          </div>
          {stageError && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {stageError}
            </p>
          )}
          <div className="flex justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button variant="secondary" onClick={() => setStageTarget(null)} disabled={saving}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Atualizando...' : 'Salvar etapa'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Delete Confirmation */}
      <Modal
        open={Boolean(deleting)}
        title="Excluir candidatura"
        onClose={() => setDeleting(null)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setDeleting(null)} disabled={deleteBusy}>
              Cancelar
            </Button>
            <Button variant="danger" onClick={handleDelete} disabled={deleteBusy}>
              {deleteBusy ? 'Excluindo...' : 'Excluir'}
            </Button>
          </>
        }
      >
        <p className="text-[13px] text-ink-secondary">
          Confirma a exclusão lógica desta candidatura?
        </p>
      </Modal>
    </div>
  )
}
