import { useEffect, useState, type FormEvent, type KeyboardEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import {
  AlertCircle,
  MessageSquareText,
  RefreshCw,
  Send,
  ShieldCheck,
  SlidersHorizontal,
  Wrench,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { ApiError, apiRequest } from '../lib/api'
import {
  PREVIEW_COLABORADORES,
  PREVIEW_EMPRESAS,
  getPreviewAiAsk,
  getPreviewSimulacao,
} from '../lib/demoPreviewData'
import type {
  AiAskResponse,
  AiReindexacaoResponse,
  AiSimulacaoAlocacao,
  AlocacaoCreateRequest,
  Colaborador,
  Empresa,
  PagedModel,
} from '../types/api'
import { FonteCard } from '../components/ai/FonteCard'
import { SimulacaoCard } from '../components/ai/SimulacaoCard'
import { Badge } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card, CardHeader } from '../components/ui/Card'
import { Skeleton } from '../components/ui/Skeleton'

interface ChatEntry {
  id: string
  pergunta: string
  resposta?: AiAskResponse
  erro?: { status?: number; mensagem: string }
}

const SUGESTOES = [
  'Quem tem experiência em Java e está disponível no bench?',
  'Simule a alocação de um desenvolvedor backend disponível em um cliente ativo.',
  'Quais vagas estão abertas ou em andamento para Senior?',
  'Qual a receita de bolo de cenoura com chocolate?',
]

function simulacaoKey(s: AiSimulacaoAlocacao): string {
  return `${s.colaboradorId}:${s.empresaId}:${s.projeto}:${s.dataInicio}:${s.percentualDedicacao}`
}

function defaultStartDate(): string {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  return d.toISOString().slice(0, 10)
}

function defaultEndDate(): string {
  const d = new Date()
  d.setDate(d.getDate() + 90)
  return d.toISOString().slice(0, 10)
}

export function AssistenteIaPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()
  const [searchParams] = useSearchParams()

  const canSimulateAndConfirm = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')
  const canReindex = hasRole('ADMIN', 'GESTOR')
  const canViewCandidates = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')

  // Chat state
  const [pergunta, setPergunta] = useState('')
  const [escopoTipo, setEscopoTipo] = useState('')
  const [habilitarFerramentas, setHabilitarFerramentas] = useState(true)
  const [sending, setSending] = useState(false)
  const [reindexing, setReindexing] = useState(false)
  const [history, setHistory] = useState<ChatEntry[]>([])
  const [confirmingKey, setConfirmingKey] = useState<string | null>(null)
  const [confirmedKeys, setConfirmedKeys] = useState<Set<string>>(() => new Set())

  // Quick simulator state
  const [simColabId, setSimColabId] = useState(searchParams.get('colaboradorId') ?? '')
  const [simEmpresaId, setSimEmpresaId] = useState('')
  const [simProjeto, setSimProjeto] = useState('')
  const [simFuncao, setSimFuncao] = useState('')
  const [simPercentual, setSimPercentual] = useState(50)
  const [simInicio, setSimInicio] = useState(defaultStartDate)
  const [simFim, setSimFim] = useState(defaultEndDate)
  const [simulating, setSimulating] = useState(false)
  const [simError, setSimError] = useState<string | null>(null)
  const [simResultado, setSimResultado] = useState<AiSimulacaoAlocacao | null>(null)

  const colaboradoresQuery = useQuery<Colaborador[]>({
    queryKey: ['assistente', 'colaboradores', isPreviewMode],
    enabled: canSimulateAndConfirm,
    queryFn: async () => {
      if (isPreviewMode) return PREVIEW_COLABORADORES
      const page = await apiRequest<PagedModel<Colaborador>>('/colaboradores?page=0&size=100')
      return page.content
    },
  })

  const empresasQuery = useQuery<Empresa[]>({
    queryKey: ['assistente', 'empresas', isPreviewMode],
    enabled: canSimulateAndConfirm,
    queryFn: async () => {
      if (isPreviewMode) return PREVIEW_EMPRESAS
      const page = await apiRequest<PagedModel<Empresa>>('/empresas?page=0&size=100')
      return page.content
    },
  })

  useEffect(() => {
    const paramId = searchParams.get('colaboradorId')
    if (paramId) {
      setSimColabId(paramId)
    } else if (!simColabId && colaboradoresQuery.data?.length) {
      setSimColabId(colaboradoresQuery.data[0].id)
    }
  }, [searchParams, colaboradoresQuery.data, simColabId])

  useEffect(() => {
    if (!simEmpresaId && empresasQuery.data?.length) {
      setSimEmpresaId(empresasQuery.data[0].id)
    }
  }, [empresasQuery.data, simEmpresaId])

  async function enviarPergunta(textoRaw?: string) {
    const texto = (textoRaw ?? pergunta).trim()
    if (!texto || sending) return

    const entryId = `msg-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`
    setHistory((prev) => [...prev, { id: entryId, pergunta: texto }])
    setPergunta('')
    setSending(true)

    try {
      const payload = {
        pergunta: texto,
        tipo: escopoTipo || null,
        topK: 5,
        habilitarFerramentas,
      }
      const resposta = isPreviewMode
        ? getPreviewAiAsk(payload)
        : await apiRequest<AiAskResponse>('/api/ai/ask', {
            method: 'POST',
            body: payload,
          })

      setHistory((prev) =>
        prev.map((item) => (item.id === entryId ? { ...item, resposta } : item)),
      )
    } catch (error) {
      const status = error instanceof ApiError ? error.status : undefined
      let mensagem = error instanceof Error ? error.message : 'Erro ao consultar o assistente.'
      if (status === 403) {
        mensagem =
          error instanceof ApiError
            ? error.message
            : 'Seu perfil não possui permissão para executar esta consulta ou ferramenta.'
      } else if (status === 429) {
        mensagem =
          'O assistente atingiu o limite máximo de chamadas de ferramentas permitido para esta consulta.'
      } else if (status === 503) {
        mensagem =
          'Provedor de IA indisponível neste ambiente. Configure Ollama (perfil ai-local) ou OpenAI.'
      }
      setHistory((prev) =>
        prev.map((item) => (item.id === entryId ? { ...item, erro: { status, mensagem } } : item)),
      )
    } finally {
      setSending(false)
    }
  }

  function handleKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault()
      void enviarPergunta()
    }
  }

  async function handleReindexar() {
    if (reindexing) return
    setReindexing(true)
    try {
      if (isPreviewMode) {
        notify({ tone: 'success', title: 'Base reindexada (preview)', description: '11 documentos atualizados em 180 ms.' })
      } else {
        const res = await apiRequest<AiReindexacaoResponse>('/api/ai/reindexar', {
          method: 'POST',
        })
        notify({
          tone: 'success',
          title: 'Índice vetorial atualizado',
          description: `${res.totalDocumentos} documento(s) reindexado(s) em ${res.duracaoMs} ms.`,
        })
      }
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Falha ao reindexar base',
        description: error instanceof Error ? error.message : 'Verifique se o provedor de embeddings está ativo.',
      })
    } finally {
      setReindexing(false)
    }
  }

  async function handleSimularRapido(event: FormEvent) {
    event.preventDefault()
    if (!simColabId || !simEmpresaId || !simProjeto.trim() || !simFuncao.trim() || !simInicio) {
      setSimError('Preencha todos os campos obrigatórios para simular.')
      return
    }

    setSimError(null)
    setSimulating(true)
    try {
      const payload = {
        colaboradorId: simColabId,
        empresaId: simEmpresaId,
        projeto: simProjeto.trim(),
        funcao: simFuncao.trim(),
        percentualDedicacao: Number(simPercentual),
        dataInicio: simInicio,
        dataFimPrevista: simFim || null,
      }
      const res = isPreviewMode
        ? getPreviewSimulacao(payload)
        : await apiRequest<AiSimulacaoAlocacao>('/api/ai/simular-alocacao', {
            method: 'POST',
            body: payload,
          })
      setSimResultado(res)
    } catch (error) {
      setSimError(error instanceof Error ? error.message : 'Não foi possível simular a alocação.')
    } finally {
      setSimulating(false)
    }
  }

  async function handleConfirmarAlocacao(simulacao: AiSimulacaoAlocacao) {
    const key = simulacaoKey(simulacao)
    setConfirmingKey(key)
    try {
      if (!isPreviewMode) {
        const body: AlocacaoCreateRequest = {
          colaboradorId: simulacao.colaboradorId,
          empresaId: simulacao.empresaId,
          projeto: simulacao.projeto,
          funcao: simulacao.funcao,
          percentualDedicacao: simulacao.percentualDedicacao,
          dataInicio: simulacao.dataInicio,
          dataFimPrevista: simulacao.dataFimPrevista,
          status: 'ATIVA',
          observacoes: 'Efetivada manualmente após simulação no Assistente de Alocação.',
        }
        await apiRequest('/alocacoes', {
          method: 'POST',
          body,
        })
        await Promise.all([
          queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
          queryClient.invalidateQueries({ queryKey: ['alocacoes'] }),
          queryClient.invalidateQueries({ queryKey: ['colaboradores'] }),
        ])
      }
      setConfirmedKeys((prev) => new Set(prev).add(key))
      notify({
        tone: 'success',
        title: isPreviewMode ? 'Alocação confirmada (preview)' : 'Alocação efetivada',
        description: `${simulacao.colaboradorNome} alocado(a) em ${simulacao.projeto}.`,
      })
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Não foi possível efetivar a alocação',
        description: error instanceof Error ? error.message : 'Erro inesperado ao persistir alocação.',
      })
    } finally {
      setConfirmingKey(null)
    }
  }

  return (
    <div className="space-y-6">
      {/* Header strip */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <p className="text-[13px] text-ink-muted">
            Consultas em linguagem natural fundamentadas no{' '}
            <span className="font-medium text-ink">pgvector</span>, com ferramentas RBAC via{' '}
            <span className="font-medium text-ink">ToolContext</span> e confirmação manual antes de
            qualquer escrita.
          </p>
        </div>
        {canReindex && (
          <Button variant="secondary" size="sm" onClick={handleReindexar} disabled={reindexing}>
            <RefreshCw
              className={`w-3.5 h-3.5 ${reindexing ? 'animate-spin' : ''}`}
              strokeWidth={1.75}
            />
            {reindexing ? 'Reindexando...' : 'Reindexar base'}
          </Button>
        )}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-[minmax(0,1fr)_390px] gap-6 items-start">
        {/* Main chat column */}
        <Card className="flex flex-col min-h-[620px]">
          <div className="flex flex-wrap items-center justify-between gap-3 px-5 py-3.5 border-b border-border-subtle">
            <div className="flex items-center gap-2">
              <MessageSquareText className="w-4 h-4 text-brand" strokeWidth={1.75} />
              <h2 className="text-[14px] font-semibold text-ink tracking-[-0.01em]">
                Assistente de Alocação (RAG + Tool Calling)
              </h2>
            </div>

            <div className="flex flex-wrap items-center gap-2.5">
              <select
                aria-label="Escopo da busca"
                value={escopoTipo}
                onChange={(e) => setEscopoTipo(e.target.value)}
                className="h-8 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[12px] text-ink focus:outline-none focus:border-brand"
              >
                <option value="">Todos os registros</option>
                <option value="COLABORADOR">Colaboradores</option>
                <option value="VAGA">Vagas</option>
                {canViewCandidates && <option value="CANDIDATO">Candidatos</option>}
              </select>

              <label className="inline-flex items-center gap-2 text-[12px] text-ink-secondary cursor-pointer select-none px-2 py-1 rounded-[6px] border border-border-subtle bg-canvas">
                <input
                  type="checkbox"
                  checked={habilitarFerramentas}
                  onChange={(e) => setHabilitarFerramentas(e.target.checked)}
                  className="accent-[var(--brand-primary)]"
                />
                <span>Tool Calling (@Tool)</span>
              </label>
            </div>
          </div>

          <div className="flex-1 p-5 space-y-5 overflow-y-auto max-h-[540px]">
            {history.length === 0 && (
              <div className="py-8 max-w-[580px] mx-auto text-center space-y-5">
                <div className="w-10 h-10 rounded-[8px] bg-brand-soft text-brand flex items-center justify-center mx-auto">
                  <ShieldCheck className="w-5 h-5" strokeWidth={1.75} />
                </div>
                <div className="space-y-1">
                  <h3 className="text-[14px] font-semibold text-ink">
                    Pergunte sobre disponibilidade, competências ou vagas
                  </h3>
                  <p className="text-[13px] text-ink-muted">
                    Respostas fora do domínio são recusadas com segurança (allowEmptyContext)
                    e simulações nunca efetivam alocações automaticamente.
                  </p>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-left">
                  {SUGESTOES.map((sugestao) => (
                    <button
                      key={sugestao}
                      type="button"
                      onClick={() => void enviarPergunta(sugestao)}
                      className="p-3 rounded-[8px] border border-border-subtle bg-canvas hover:border-border-strong text-[12px] text-ink-secondary hover:text-ink text-left transition-colors"
                    >
                      {sugestao}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {history.map((entry) => (
              <div key={entry.id} className="space-y-3">
                {/* User bubble */}
                <div className="flex justify-end">
                  <div className="max-w-[85%] rounded-[8px] bg-brand text-white px-3.5 py-2.5 text-[13px]">
                    {entry.pergunta}
                  </div>
                </div>

                {/* Assistant response */}
                {!entry.resposta && !entry.erro && (
                  <div className="rounded-[8px] border border-border-subtle bg-canvas p-4 space-y-2.5">
                    <Skeleton className="h-4 w-3/4" />
                    <Skeleton className="h-4 w-1/2" />
                  </div>
                )}

                {entry.erro && (
                  <div className="rounded-[8px] border border-state-conflict-border bg-state-conflict-bg p-3.5 text-[13px] text-state-conflict flex items-start gap-2.5">
                    <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" strokeWidth={1.75} />
                    <div>
                      <p className="font-medium">
                        {entry.erro.status ? `Erro HTTP ${entry.erro.status}` : 'Erro na consulta'}
                      </p>
                      <p className="mt-0.5">{entry.erro.mensagem}</p>
                    </div>
                  </div>
                )}

                {entry.resposta && (
                  <div className="rounded-[8px] border border-border-subtle bg-canvas p-4 space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <Badge tone={entry.resposta.fundamentada ? 'available' : 'partial'} dot>
                        {entry.resposta.fundamentada
                          ? 'Fundamentada na base'
                          : 'Sem evidências na base'}
                      </Badge>
                      <span className="text-[11px] text-ink-muted tabular-nums">
                        {entry.resposta.latenciaMs} ms
                        {entry.resposta.tokensTotal !== null
                          ? ` · ${entry.resposta.tokensTotal} tokens`
                          : ''}
                      </span>
                    </div>

                    <p className="text-[13px] text-ink whitespace-pre-line leading-relaxed">
                      {entry.resposta.resposta}
                    </p>

                    {entry.resposta.ferramentasAcionadas.length > 0 && (
                      <div className="space-y-1.5">
                        <p className="text-[11px] font-medium uppercase tracking-[0.04em] text-ink-muted flex items-center gap-1.5">
                          <Wrench className="w-3 h-3" strokeWidth={1.75} />
                          Ferramentas acionadas
                        </p>
                        <div className="flex flex-wrap gap-1.5">
                          {entry.resposta.ferramentasAcionadas.map((tool, index) => (
                            <Badge key={`${tool}-${index}`} tone="active">
                              {tool}
                            </Badge>
                          ))}
                        </div>
                      </div>
                    )}

                    {entry.resposta.fontes.length > 0 && (
                      <div className="space-y-2">
                        <p className="text-[11px] font-medium uppercase tracking-[0.04em] text-ink-muted">
                          Fontes recuperadas ({entry.resposta.fontes.length})
                        </p>
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                          {entry.resposta.fontes.map((fonte) => (
                            <FonteCard key={fonte.documentId} fonte={fonte} />
                          ))}
                        </div>
                      </div>
                    )}

                    {entry.resposta.simulacoes.length > 0 && (
                      <div className="space-y-2">
                        <p className="text-[11px] font-medium uppercase tracking-[0.04em] text-ink-muted">
                          Simulações sugeridas
                        </p>
                        {entry.resposta.simulacoes.map((sim) => {
                          const key = simulacaoKey(sim)
                          return (
                            <SimulacaoCard
                              key={key}
                              simulacao={sim}
                              canConfirm={canSimulateAndConfirm}
                              isConfirming={confirmingKey === key}
                              confirmed={confirmedKeys.has(key)}
                              onConfirm={handleConfirmarAlocacao}
                            />
                          )
                        })}
                      </div>
                    )}
                  </div>
                )}
              </div>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault()
              void enviarPergunta()
            }}
            className="p-4 border-t border-border-subtle bg-surface"
          >
            <div className="flex items-end gap-2">
              <textarea
                rows={2}
                value={pergunta}
                onChange={(e) => setPergunta(e.target.value)}
                onKeyDown={handleKeyDown}
                maxLength={1000}
                placeholder="Ex.: Quem domina Java 21 e está disponível nos próximos 30 dias?"
                className="flex-1 resize-none rounded-[6px] bg-canvas border border-border-subtle px-3 py-2 text-[13px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand"
              />
              <Button type="submit" variant="primary" disabled={sending || !pergunta.trim()}>
                <Send className="w-3.5 h-3.5" strokeWidth={1.75} />
                Enviar
              </Button>
            </div>
            <p className="text-[11px] text-ink-subtle mt-1.5">
              Enter envia · Shift+Enter quebra linha · Máximo de 1000 caracteres
            </p>
          </form>
        </Card>

        {/* Quick simulator side panel */}
        <div className="space-y-4">
          <Card>
            <CardHeader
              title="Simulador Rápido"
              description="Analisa capacidade via sweep-line sem gravar no banco."
              action={<SlidersHorizontal className="w-4 h-4 text-ink-muted" strokeWidth={1.75} />}
            />

            {!canSimulateAndConfirm ? (
              <div className="p-5 text-[13px] text-ink-muted space-y-2">
                <p>
                  Seu perfil atual é somente leitura. Simulações e efetivação de alocações estão
                  disponíveis apenas para <strong>ADMIN</strong>, <strong>GESTOR</strong> e{' '}
                  <strong>RECRUTADOR</strong>.
                </p>
              </div>
            ) : (
              <form onSubmit={handleSimularRapido} className="p-5 space-y-3.5">
                <div className="space-y-1">
                  <label htmlFor="sim-colab" className="text-[12px] font-medium text-ink-secondary">
                    Profissional
                  </label>
                  <select
                    id="sim-colab"
                    value={simColabId}
                    onChange={(e) => setSimColabId(e.target.value)}
                    className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
                  >
                    <option value="">Selecione...</option>
                    {(colaboradoresQuery.data ?? []).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.nome} ({c.ocupacaoAtualPercentual}% ocupado)
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1">
                  <label htmlFor="sim-empresa" className="text-[12px] font-medium text-ink-secondary">
                    Empresa cliente
                  </label>
                  <select
                    id="sim-empresa"
                    value={simEmpresaId}
                    onChange={(e) => setSimEmpresaId(e.target.value)}
                    className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink focus:outline-none focus:border-brand"
                  >
                    <option value="">Selecione...</option>
                    {(empresasQuery.data ?? []).map((emp) => (
                      <option key={emp.id} value={emp.id}>
                        {emp.nomeFantasia}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-1 gap-3">
                  <div className="space-y-1">
                    <label htmlFor="sim-projeto" className="text-[12px] font-medium text-ink-secondary">
                      Projeto
                    </label>
                    <input
                      id="sim-projeto"
                      value={simProjeto}
                      onChange={(e) => setSimProjeto(e.target.value)}
                      maxLength={120}
                      placeholder="Ex.: Plataforma de Pagamentos"
                      className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand"
                    />
                  </div>
                  <div className="space-y-1">
                    <label htmlFor="sim-funcao" className="text-[12px] font-medium text-ink-secondary">
                      Função
                    </label>
                    <input
                      id="sim-funcao"
                      value={simFuncao}
                      onChange={(e) => setSimFuncao(e.target.value)}
                      maxLength={80}
                      placeholder="Ex.: Tech Lead Java"
                      className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand"
                    />
                  </div>
                </div>

                <div className="space-y-1">
                  <div className="flex items-center justify-between text-[12px]">
                    <label htmlFor="sim-pct" className="font-medium text-ink-secondary">
                      Dedicação
                    </label>
                    <span className="font-medium text-ink tabular-nums">{simPercentual}%</span>
                  </div>
                  <input
                    id="sim-pct"
                    type="range"
                    min={10}
                    max={100}
                    step={5}
                    value={simPercentual}
                    onChange={(e) => setSimPercentual(Number(e.target.value))}
                    className="w-full accent-[var(--brand-primary)]"
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div className="space-y-1">
                    <label htmlFor="sim-inicio" className="text-[12px] font-medium text-ink-secondary">
                      Início
                    </label>
                    <input
                      id="sim-inicio"
                      type="date"
                      value={simInicio}
                      onChange={(e) => setSimInicio(e.target.value)}
                      className="w-full h-9 px-2 rounded-[6px] bg-canvas border border-border-subtle text-[12px] text-ink focus:outline-none focus:border-brand"
                    />
                  </div>
                  <div className="space-y-1">
                    <label htmlFor="sim-fim" className="text-[12px] font-medium text-ink-secondary">
                      Fim previsto
                    </label>
                    <input
                      id="sim-fim"
                      type="date"
                      value={simFim}
                      onChange={(e) => setSimFim(e.target.value)}
                      className="w-full h-9 px-2 rounded-[6px] bg-canvas border border-border-subtle text-[12px] text-ink focus:outline-none focus:border-brand"
                    />
                  </div>
                </div>

                {simError && (
                  <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-2.5 py-2">
                    {simError}
                  </p>
                )}

                <Button type="submit" variant="primary" className="w-full" disabled={simulating}>
                  {simulating ? 'Simulando...' : 'Simular cenário'}
                </Button>
              </form>
            )}
          </Card>

          {simResultado && (
            <SimulacaoCard
              simulacao={simResultado}
              canConfirm={canSimulateAndConfirm}
              isConfirming={confirmingKey === simulacaoKey(simResultado)}
              confirmed={confirmedKeys.has(simulacaoKey(simResultado))}
              onConfirm={handleConfirmarAlocacao}
            />
          )}
        </div>
      </div>
    </div>
  )
}
