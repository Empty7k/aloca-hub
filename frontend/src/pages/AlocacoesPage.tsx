import { useMemo, useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarRange, List, Plus, Trash2, CheckCircle2, StopCircle } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_ALOCACOES,
  PREVIEW_COLABORADORES,
  PREVIEW_EMPRESAS,
  getPreviewSimulacao,
} from '../lib/demoPreviewData'
import {
  STATUS_ALOCACAO_LABELS,
  formatDate,
  formatPercent,
} from '../lib/format'
import type {
  AiSimulacaoAlocacao,
  Alocacao,
  AlocacaoCreateRequest,
  Colaborador,
  Empresa,
  PagedModel,
  StatusAlocacao,
} from '../types/api'
import { SimulacaoCard } from '../components/ai/SimulacaoCard'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Modal } from '../components/ui/Modal'
import { Skeleton } from '../components/ui/Skeleton'

const STATUS_TONE: Record<StatusAlocacao, BadgeTone> = {
  ATIVA: 'active',
  PLANEJADA: 'partial',
  ENCERRADA: 'neutral',
  CANCELADA: 'conflict',
}

type ViewMode = 'tabela' | 'timeline'

export function AlocacoesPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()

  const canWrite = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')
  const canDelete = hasRole('ADMIN', 'GESTOR')

  const [view, setView] = useState<ViewMode>('tabela')
  const [statusFilter, setStatusFilter] = useState('')
  const [colaboradorFilter, setColaboradorFilter] = useState('')
  const [empresaFilter, setEmpresaFilter] = useState('')
  const [page, setPage] = useState(0)

  // New allocation modal
  const [createOpen, setCreateOpen] = useState(false)
  const [formColabId, setFormColabId] = useState('')
  const [formEmpresaId, setFormEmpresaId] = useState('')
  const [formProjeto, setFormProjeto] = useState('')
  const [formFuncao, setFormFuncao] = useState('')
  const [formPercentual, setFormPercentual] = useState(50)
  const [formInicio, setFormInicio] = useState(() => new Date().toISOString().slice(0, 10))
  const [formFim, setFormFim] = useState('')
  const [formStatus, setFormStatus] = useState<StatusAlocacao>('ATIVA')
  const [saving, setSaving] = useState(false)
  const [simPreview, setSimPreview] = useState<AiSimulacaoAlocacao | null>(null)
  const [formError, setFormError] = useState<string | null>(null)

  // Action confirmation modal
  const [pendingAction, setPendingAction] = useState<{
    type: 'ativar' | 'encerrar' | 'excluir'
    alocacao: Alocacao
  } | null>(null)
  const [actionBusy, setActionBusy] = useState(false)

  const refsQuery = useQuery({
    queryKey: ['alocacoes', 'refs', isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        return { colaboradores: PREVIEW_COLABORADORES, empresas: PREVIEW_EMPRESAS }
      }
      const [colabs, emps] = await Promise.all([
        apiRequest<PagedModel<Colaborador>>('/colaboradores?page=0&size=100'),
        apiRequest<PagedModel<Empresa>>('/empresas?page=0&size=100'),
      ])
      return { colaboradores: colabs.content, empresas: emps.content }
    },
  })

  const alocacoesQuery = useQuery<PagedModel<Alocacao>>({
    queryKey: ['alocacoes', page, statusFilter, colaboradorFilter, empresaFilter, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_ALOCACOES.filter((a) => {
          if (statusFilter && a.status !== statusFilter) return false
          if (colaboradorFilter && a.colaboradorId !== colaboradorFilter) return false
          if (empresaFilter && a.empresaId !== empresaFilter) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 20, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '20' })
      if (statusFilter) params.set('status', statusFilter)
      if (colaboradorFilter) params.set('colaboradorId', colaboradorFilter)
      if (empresaFilter) params.set('empresaId', empresaFilter)
      return apiRequest<PagedModel<Alocacao>>(`/alocacoes?${params.toString()}`)
    },
  })

  const colabMap = new Map((refsQuery.data?.colaboradores ?? []).map((c) => [c.id, c.nome]))
  const empMap = new Map((refsQuery.data?.empresas ?? []).map((e) => [e.id, e.nomeFantasia]))
  const rows = alocacoesQuery.data?.content ?? []
  const totalPages = alocacoesQuery.data?.page.totalPages ?? 1

  const timelineBounds = useMemo(() => {
    const now = Date.now()
    let min = now - 30 * 86_400_000
    let max = now + 120 * 86_400_000
    for (const a of rows) {
      const start = new Date(`${a.dataInicio}T00:00:00`).getTime()
      const end = a.dataFimPrevista
        ? new Date(`${a.dataFimPrevista}T00:00:00`).getTime()
        : start + 90 * 86_400_000
      if (start < min) min = start
      if (end > max) max = end
    }
    return { min, span: Math.max(86_400_000, max - min) }
  }, [rows])

  async function refreshAll() {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['alocacoes'] }),
      queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
      queryClient.invalidateQueries({ queryKey: ['colaboradores'] }),
    ])
  }

  async function handlePreSimular() {
    if (!formColabId || !formEmpresaId || !formProjeto.trim() || !formFuncao.trim() || !formInicio) {
      setFormError('Preencha os campos obrigatórios antes de pré-simular.')
      return
    }
    setFormError(null)
    setSaving(true)
    try {
      const payload = {
        colaboradorId: formColabId,
        empresaId: formEmpresaId,
        projeto: formProjeto.trim(),
        funcao: formFuncao.trim(),
        percentualDedicacao: Number(formPercentual),
        dataInicio: formInicio,
        dataFimPrevista: formFim || null,
      }
      const res = isPreviewMode
        ? getPreviewSimulacao(payload)
        : await apiRequest<AiSimulacaoAlocacao>('/api/ai/simular-alocacao', {
            method: 'POST',
            body: payload,
          })
      setSimPreview(res)
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Erro ao pré-simular alocação.')
    } finally {
      setSaving(false)
    }
  }

  async function handleCriar(event: FormEvent) {
    event.preventDefault()
    if (!formColabId || !formEmpresaId || !formProjeto.trim() || !formFuncao.trim() || !formInicio) {
      setFormError('Preencha todos os campos obrigatórios.')
      return
    }
    setFormError(null)
    setSaving(true)
    try {
      if (!isPreviewMode) {
        const body: AlocacaoCreateRequest = {
          colaboradorId: formColabId,
          empresaId: formEmpresaId,
          projeto: formProjeto.trim(),
          funcao: formFuncao.trim(),
          percentualDedicacao: Number(formPercentual),
          dataInicio: formInicio,
          dataFimPrevista: formFim || null,
          status: formStatus,
        }
        await apiRequest('/alocacoes', { method: 'POST', body })
        await refreshAll()
      }
      setCreateOpen(false)
      setSimPreview(null)
      setFormProjeto('')
      setFormFuncao('')
      notify({ tone: 'success', title: 'Alocação registrada', description: 'Capacidade atualizada com validação sweep-line.' })
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Erro ao criar alocação.')
    } finally {
      setSaving(false)
    }
  }

  async function handleConfirmAction() {
    if (!pendingAction) return
    setActionBusy(true)
    try {
      const { type, alocacao } = pendingAction
      if (!isPreviewMode) {
        if (type === 'ativar') {
          await apiRequest(`/alocacoes/${alocacao.id}/ativar`, { method: 'PATCH' })
        } else if (type === 'encerrar') {
          await apiRequest(`/alocacoes/${alocacao.id}/encerrar`, {
            method: 'PATCH',
            body: { dataFimReal: new Date().toISOString().slice(0, 10) },
          })
        } else {
          await apiRequest(`/alocacoes/${alocacao.id}`, { method: 'DELETE' })
        }
        await refreshAll()
      }
      notify({ tone: 'success', title: 'Operação concluída', description: `Alocação atualizada (${type}).` })
      setPendingAction(null)
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Falha na operação',
        description: error instanceof Error ? error.message : 'Não foi possível concluir a ação.',
      })
    } finally {
      setActionBusy(false)
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex rounded-[6px] border border-border-subtle bg-surface p-0.5">
          <button
            type="button"
            onClick={() => setView('tabela')}
            className={`inline-flex items-center gap-1.5 h-8 px-3 rounded-[5px] text-[12px] font-medium transition-colors ${
              view === 'tabela' ? 'bg-brand-soft text-ink' : 'text-ink-muted hover:text-ink'
            }`}
          >
            <List className="w-3.5 h-3.5" strokeWidth={1.75} />
            Tabela
          </button>
          <button
            type="button"
            onClick={() => setView('timeline')}
            className={`inline-flex items-center gap-1.5 h-8 px-3 rounded-[5px] text-[12px] font-medium transition-colors ${
              view === 'timeline' ? 'bg-brand-soft text-ink' : 'text-ink-muted hover:text-ink'
            }`}
          >
            <CalendarRange className="w-3.5 h-3.5" strokeWidth={1.75} />
            Timeline
          </button>
        </div>

        {canWrite && (
          <Button
            variant="primary"
            size="sm"
            onClick={() => {
              setSimPreview(null)
              setFormError(null)
              if (!formColabId && refsQuery.data?.colaboradores.length) {
                setFormColabId(refsQuery.data.colaboradores[0].id)
              }
              if (!formEmpresaId && refsQuery.data?.empresas.length) {
                setFormEmpresaId(refsQuery.data.empresas[0].id)
              }
              setCreateOpen(true)
            }}
          >
            <Plus className="w-3.5 h-3.5" strokeWidth={1.75} />
            Nova alocação
          </Button>
        )}
      </div>

      <Card className="p-4">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <select
            aria-label="Filtrar por profissional"
            value={colaboradorFilter}
            onChange={(e) => {
              setColaboradorFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todos os profissionais</option>
            {(refsQuery.data?.colaboradores ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por cliente"
            value={empresaFilter}
            onChange={(e) => {
              setEmpresaFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todos os clientes</option>
            {(refsQuery.data?.empresas ?? []).map((e) => (
              <option key={e.id} value={e.id}>
                {e.nomeFantasia}
              </option>
            ))}
          </select>

          <select
            aria-label="Filtrar por status"
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
          >
            <option value="">Todos os status</option>
            {(Object.keys(STATUS_ALOCACAO_LABELS) as StatusAlocacao[]).map((s) => (
              <option key={s} value={s}>
                {STATUS_ALOCACAO_LABELS[s]}
              </option>
            ))}
          </select>
        </div>
      </Card>

      <Card>
        {alocacoesQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={CalendarRange}
            title="Nenhuma alocação encontrada"
            description="Crie uma nova alocação ou ajuste os filtros selecionados."
          />
        ) : view === 'tabela' ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Profissional</th>
                  <th className="py-3 px-4 font-medium">Projeto / Cliente</th>
                  <th className="py-3 px-4 font-medium">Período</th>
                  <th className="py-3 px-4 font-medium">Dedicação</th>
                  <th className="py-3 px-4 font-medium">Status</th>
                  {canWrite && <th className="py-3 px-5 font-medium text-right">Ações</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((a) => (
                  <tr key={a.id} className="hover:bg-canvas transition-colors">
                    <td className="py-3 px-5 font-medium text-ink">
                      {colabMap.get(a.colaboradorId) ?? a.colaboradorId}
                    </td>
                    <td className="py-3 px-4">
                      <p className="text-ink">{a.projeto}</p>
                      <p className="text-[12px] text-ink-muted">
                        {empMap.get(a.empresaId) ?? 'Cliente'} · {a.funcao}
                      </p>
                    </td>
                    <td className="py-3 px-4 text-ink-secondary tabular-nums whitespace-nowrap">
                      {formatDate(a.dataInicio)} — {formatDate(a.dataFimPrevista)}
                    </td>
                    <td className="py-3 px-4 font-medium text-ink tabular-nums">
                      {formatPercent(a.percentualDedicacao)}
                    </td>
                    <td className="py-3 px-4">
                      <Badge tone={STATUS_TONE[a.status]} dot>
                        {STATUS_ALOCACAO_LABELS[a.status]}
                      </Badge>
                    </td>
                    {canWrite && (
                      <td className="py-3 px-5">
                        <div className="flex items-center justify-end gap-1">
                          {a.status === 'PLANEJADA' && (
                            <Button
                              variant="ghost"
                              size="sm"
                              title="Ativar alocação"
                              onClick={() => setPendingAction({ type: 'ativar', alocacao: a })}
                            >
                              <CheckCircle2 className="w-3.5 h-3.5 text-state-available" />
                            </Button>
                          )}
                          {(a.status === 'ATIVA' || a.status === 'PLANEJADA') && (
                            <Button
                              variant="ghost"
                              size="sm"
                              title="Encerrar alocação"
                              onClick={() => setPendingAction({ type: 'encerrar', alocacao: a })}
                            >
                              <StopCircle className="w-3.5 h-3.5 text-state-partial" />
                            </Button>
                          )}
                          {canDelete && (
                            <Button
                              variant="ghost"
                              size="sm"
                              title="Excluir alocação"
                              onClick={() => setPendingAction({ type: 'excluir', alocacao: a })}
                            >
                              <Trash2 className="w-3.5 h-3.5 text-state-conflict" />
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
        ) : (
          <div className="p-5 space-y-3">
            {rows.map((a) => {
              const start = new Date(`${a.dataInicio}T00:00:00`).getTime()
              const end = a.dataFimPrevista
                ? new Date(`${a.dataFimPrevista}T00:00:00`).getTime()
                : start + 90 * 86_400_000
              const leftPct = Math.max(0, Math.min(100, ((start - timelineBounds.min) / timelineBounds.span) * 100))
              const widthPct = Math.max(6, Math.min(100 - leftPct, ((end - start) / timelineBounds.span) * 100))
              return (
                <div key={a.id} className="grid grid-cols-1 md:grid-cols-[220px_1fr] gap-3 items-center">
                  <div className="min-w-0">
                    <p className="text-[13px] font-medium text-ink truncate">
                      {colabMap.get(a.colaboradorId) ?? a.colaboradorId}
                    </p>
                    <p className="text-[12px] text-ink-muted truncate">
                      {a.projeto} · {formatPercent(a.percentualDedicacao)}
                    </p>
                  </div>
                  <div className="h-8 rounded-[6px] bg-surface-track relative overflow-hidden">
                    <div
                      style={{ left: `${leftPct}%`, width: `${widthPct}%` }}
                      className={`absolute top-1 bottom-1 rounded-[5px] px-2 flex items-center text-[11px] font-medium truncate ${
                        a.status === 'ATIVA'
                          ? 'bg-brand text-white'
                          : a.status === 'PLANEJADA'
                            ? 'bg-accent text-white'
                            : 'bg-capacity-bench text-ink'
                      }`}
                      title={`${a.projeto}: ${formatDate(a.dataInicio)} — ${formatDate(a.dataFimPrevista)}`}
                    >
                      {formatDate(a.dataInicio)} — {formatDate(a.dataFimPrevista)}
                    </div>
                  </div>
                </div>
              )
            })}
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

      <Modal
        open={createOpen}
        title="Nova alocação"
        description="Validação temporal de capacidade ≤ 100% garantida pelo backend."
        onClose={() => setCreateOpen(false)}
        maxWidthClassName="max-w-[620px]"
      >
        <form onSubmit={handleCriar} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="aloc-colab" className="text-[12px] font-medium text-ink-secondary">Profissional</label>
              <select
                id="aloc-colab"
                name="colaboradorId"
                value={formColabId}
                onChange={(e) => setFormColabId(e.target.value)}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                {(refsQuery.data?.colaboradores ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nome}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-empresa" className="text-[12px] font-medium text-ink-secondary">Cliente</label>
              <select
                id="aloc-empresa"
                name="empresaId"
                value={formEmpresaId}
                onChange={(e) => setFormEmpresaId(e.target.value)}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                {(refsQuery.data?.empresas ?? []).map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.nomeFantasia}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-projeto" className="text-[12px] font-medium text-ink-secondary">Projeto</label>
              <input
                id="aloc-projeto"
                name="projeto"
                value={formProjeto}
                onChange={(e) => setFormProjeto(e.target.value)}
                maxLength={120}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-funcao" className="text-[12px] font-medium text-ink-secondary">Função</label>
              <input
                id="aloc-funcao"
                name="funcao"
                value={formFuncao}
                onChange={(e) => setFormFuncao(e.target.value)}
                maxLength={80}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-percentual" className="text-[12px] font-medium text-ink-secondary">Dedicação (%)</label>
              <input
                id="aloc-percentual"
                name="percentualDedicacao"
                type="number"
                min={1}
                max={100}
                value={formPercentual}
                onChange={(e) => setFormPercentual(Number(e.target.value))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink tabular-nums"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-status" className="text-[12px] font-medium text-ink-secondary">Status inicial</label>
              <select
                id="aloc-status"
                name="status"
                value={formStatus}
                onChange={(e) => setFormStatus(e.target.value as StatusAlocacao)}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                <option value="ATIVA">Ativa</option>
                <option value="PLANEJADA">Planejada</option>
              </select>
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-inicio" className="text-[12px] font-medium text-ink-secondary">Data início</label>
              <input
                id="aloc-inicio"
                name="dataInicio"
                type="date"
                value={formInicio}
                onChange={(e) => setFormInicio(e.target.value)}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="aloc-fim" className="text-[12px] font-medium text-ink-secondary">Data fim prevista</label>
              <input
                id="aloc-fim"
                name="dataFimPrevista"
                type="date"
                value={formFim}
                onChange={(e) => setFormFim(e.target.value)}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
          </div>

          {formError && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {formError}
            </p>
          )}

          {simPreview && <SimulacaoCard simulacao={simPreview} canConfirm={false} />}

          <div className="flex flex-wrap items-center justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button type="button" variant="secondary" onClick={handlePreSimular} disabled={saving}>
              Pré-simular antes de gravar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Salvando...' : 'Criar alocação'}
            </Button>
          </div>
        </form>
      </Modal>

      <Modal
        open={Boolean(pendingAction)}
        title={
          pendingAction?.type === 'ativar'
            ? 'Ativar alocação planejada'
            : pendingAction?.type === 'encerrar'
              ? 'Encerrar alocação'
              : 'Excluir alocação'
        }
        onClose={() => setPendingAction(null)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setPendingAction(null)} disabled={actionBusy}>
              Cancelar
            </Button>
            <Button
              variant={pendingAction?.type === 'excluir' ? 'danger' : 'primary'}
              onClick={handleConfirmAction}
              disabled={actionBusy}
            >
              {actionBusy ? 'Processando...' : 'Confirmar'}
            </Button>
          </>
        }
      >
        {pendingAction && (
          <p className="text-[13px] text-ink-secondary">
            Confirma <strong>{pendingAction.type}</strong> a alocação de{' '}
            <strong>
              {colabMap.get(pendingAction.alocacao.colaboradorId) ?? pendingAction.alocacao.colaboradorId}
            </strong>{' '}
            no projeto <strong>{pendingAction.alocacao.projeto}</strong>?
          </p>
        )}
      </Modal>
    </div>
  )
}
