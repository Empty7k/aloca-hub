import { useState } from 'react'
import { AlertTriangle, CheckCircle2, ShieldAlert } from 'lucide-react'
import type { AiSimulacaoAlocacao } from '../../types/api'
import { formatDate, formatPercent } from '../../lib/format'
import { Badge } from '../ui/Badge'
import { Button } from '../ui/Button'
import { CapacityBar } from '../ui/CapacityBar'
import { Modal } from '../ui/Modal'

interface SimulacaoCardProps {
  simulacao: AiSimulacaoAlocacao
  canConfirm: boolean
  isConfirming?: boolean
  confirmed?: boolean
  onConfirm?: (simulacao: AiSimulacaoAlocacao) => Promise<void> | void
}

export function SimulacaoCard({
  simulacao,
  canConfirm,
  isConfirming = false,
  confirmed = false,
  onConfirm,
}: SimulacaoCardProps) {
  const [confirmOpen, setConfirmOpen] = useState(false)

  async function handleConfirmSubmit() {
    if (!onConfirm) return
    await onConfirm(simulacao)
    setConfirmOpen(false)
  }

  return (
    <>
      <div className="rounded-[8px] border border-border-subtle bg-surface p-4 space-y-3.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone={simulacao.viavel ? 'available' : 'conflict'} dot>
              {simulacao.viavel ? 'Viável' : 'Inviável'}
            </Badge>
            <Badge tone={confirmed ? 'active' : 'partial'}>
              {confirmed ? 'Alocação efetivada' : 'Simulação — não gravada'}
            </Badge>
          </div>
          <span className="text-[12px] font-medium text-ink-muted tabular-nums">
            {formatPercent(simulacao.percentualDedicacao)} de dedicação
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-4 gap-y-2 text-[13px]">
          <div>
            <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Profissional</p>
            <p className="font-medium text-ink truncate">{simulacao.colaboradorNome}</p>
          </div>
          <div>
            <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Cliente</p>
            <p className="font-medium text-ink truncate">{simulacao.empresaNome}</p>
          </div>
          <div>
            <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Projeto / Função</p>
            <p className="text-ink truncate">
              {simulacao.projeto} · {simulacao.funcao}
            </p>
          </div>
          <div>
            <p className="text-[11px] uppercase tracking-[0.04em] text-ink-muted">Período</p>
            <p className="text-ink tabular-nums">
              {formatDate(simulacao.dataInicio)} — {formatDate(simulacao.dataFimPrevista)}
            </p>
          </div>
        </div>

        <div className="pt-2 border-t border-border-subtle space-y-1.5">
          <div className="flex items-center justify-between text-[12px]">
            <span className="text-ink-muted">Pico de ocupação no período</span>
            <span className="font-medium text-ink tabular-nums">
              {formatPercent(simulacao.picoOcupacaoAtualPercentual)} →{' '}
              {formatPercent(simulacao.picoOcupacaoProjetadoPercentual)}
            </span>
          </div>
          <CapacityBar percentage={simulacao.picoOcupacaoProjetadoPercentual} showLabel={false} />
        </div>

        {simulacao.alertas.length > 0 && (
          <ul className="space-y-1.5 pt-1">
            {simulacao.alertas.map((alerta) => (
              <li
                key={alerta}
                className={`flex items-start gap-2 text-[12px] px-2.5 py-2 rounded-[6px] border ${
                  simulacao.viavel
                    ? 'bg-state-partial-bg text-state-partial border-state-partial-border'
                    : 'bg-state-conflict-bg text-state-conflict border-state-conflict-border'
                }`}
              >
                <AlertTriangle className="w-3.5 h-3.5 shrink-0 mt-0.5" strokeWidth={1.75} />
                <span>{alerta}</span>
              </li>
            ))}
          </ul>
        )}

        {simulacao.conflitos.length > 0 && (
          <div className="text-[12px] space-y-1">
            <p className="font-medium text-ink-secondary">Alocações sobrepostas</p>
            {simulacao.conflitos.map((conflito) => (
              <div
                key={conflito.alocacaoId}
                className="flex items-center justify-between gap-2 px-2.5 py-1.5 rounded-[6px] bg-canvas border border-border-subtle"
              >
                <span className="truncate text-ink">
                  {conflito.empresaNome} · {conflito.projeto}
                </span>
                <span className="tabular-nums text-ink-muted shrink-0">
                  {formatPercent(conflito.percentualDedicacao)}
                </span>
              </div>
            ))}
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-border-subtle">
          <p className="text-[12px] text-ink-muted flex items-center gap-1.5">
            {confirmed ? (
              <>
                <CheckCircle2 className="w-3.5 h-3.5 text-state-available" strokeWidth={1.75} />
                <span>Alocação registrada com sucesso.</span>
              </>
            ) : (
              <>
                <ShieldAlert className="w-3.5 h-3.5 text-ink-muted" strokeWidth={1.75} />
                <span>
                  {canConfirm
                    ? 'Efetivação exige confirmação manual.'
                    : 'Perfil somente leitura: efetivação restrita a ADMIN, GESTOR ou RECRUTADOR.'}
                </span>
              </>
            )}
          </p>

          {canConfirm && simulacao.viavel && !confirmed && onConfirm && (
            <Button
              variant="primary"
              size="sm"
              disabled={isConfirming}
              onClick={() => setConfirmOpen(true)}
            >
              Confirmar e efetivar alocação
            </Button>
          )}
        </div>
      </div>

      <Modal
        open={confirmOpen}
        title="Confirmar efetivação da alocação"
        description="A simulação ainda não foi gravada. Revise os dados antes de persistir em POST /alocacoes."
        onClose={() => setConfirmOpen(false)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setConfirmOpen(false)} disabled={isConfirming}>
              Cancelar
            </Button>
            <Button variant="primary" onClick={handleConfirmSubmit} disabled={isConfirming}>
              {isConfirming ? 'Gravando alocação...' : 'Confirmar gravação'}
            </Button>
          </>
        }
      >
        <div className="space-y-3 text-[13px]">
          <div className="rounded-[8px] border border-border-subtle bg-canvas p-3.5 space-y-2">
            <div className="flex justify-between gap-3">
              <span className="text-ink-muted">Profissional</span>
              <span className="font-medium text-ink">{simulacao.colaboradorNome}</span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-ink-muted">Cliente</span>
              <span className="font-medium text-ink">{simulacao.empresaNome}</span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-ink-muted">Projeto</span>
              <span className="font-medium text-ink">{simulacao.projeto}</span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-ink-muted">Função</span>
              <span className="font-medium text-ink">{simulacao.funcao}</span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-ink-muted">Dedicação</span>
              <span className="font-medium text-ink tabular-nums">
                {formatPercent(simulacao.percentualDedicacao)}
              </span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-ink-muted">Período</span>
              <span className="font-medium text-ink tabular-nums">
                {formatDate(simulacao.dataInicio)} — {formatDate(simulacao.dataFimPrevista)}
              </span>
            </div>
            <div className="flex justify-between gap-3 pt-2 border-t border-border-subtle">
              <span className="text-ink-muted">Pico projetado</span>
              <span className="font-semibold text-ink tabular-nums">
                {formatPercent(simulacao.picoOcupacaoProjetadoPercentual)}
              </span>
            </div>
          </div>
          <p className="text-[12px] text-ink-muted">
            Ao confirmar, a alocação será criada com status <strong>ATIVA</strong> (ou conforme regra
            da API) e o registro ficará auditado em seu usuário.
          </p>
        </div>
      </Modal>
    </>
  )
}
