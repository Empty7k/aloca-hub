import { describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { SimulacaoCard } from './SimulacaoCard'
import type { AiSimulacaoAlocacao } from '../../types/api'

const SIMULACAO_VIAVEL: AiSimulacaoAlocacao = {
  viavel: true,
  requerConfirmacaoManual: true,
  efetivada: false,
  colaboradorId: 'col-1',
  colaboradorNome: 'Gabriel Martins Rocha',
  empresaId: 'emp-1',
  empresaNome: 'Vertex Pay',
  projeto: 'Motor de Liquidação v2',
  funcao: 'Backend Java',
  percentualDedicacao: 60,
  dataInicio: '2026-06-01',
  dataFimPrevista: '2026-08-31',
  picoOcupacaoAtualPercentual: 20,
  picoOcupacaoProjetadoPercentual: 80,
  capacidadeRestanteAposSimulacaoPercentual: 20,
  alertas: ['Atenção: verifique disponibilidade de onboarding.'],
  conflitos: [],
}

describe('SimulacaoCard', () => {
  it('exige confirmação manual no modal antes de chamar onConfirm', async () => {
    const user = userEvent.setup()
    const onConfirm = vi.fn().mockResolvedValue(undefined)

    render(
      <SimulacaoCard
        simulacao={SIMULACAO_VIAVEL}
        canConfirm
        onConfirm={onConfirm}
      />,
    )

    expect(screen.getByText('Viável')).toBeInTheDocument()
    expect(screen.getByText('Simulação — não gravada')).toBeInTheDocument()
    expect(screen.getByText('20% → 80%')).toBeInTheDocument()
    expect(screen.getByText(/verifique disponibilidade de onboarding/i)).toBeInTheDocument()

    // Clicar no botão do card abre o modal, NÃO chama onConfirm diretamente
    await user.click(screen.getByRole('button', { name: 'Confirmar e efetivar alocação' }))
    expect(onConfirm).not.toHaveBeenCalled()
    expect(screen.getByRole('dialog', { name: 'Confirmar efetivação da alocação' })).toBeInTheDocument()

    // Apenas confirmar dentro do modal aciona onConfirm
    await user.click(screen.getByRole('button', { name: 'Confirmar gravação' }))
    expect(onConfirm).toHaveBeenCalledTimes(1)
    expect(onConfirm).toHaveBeenCalledWith(SIMULACAO_VIAVEL)
  })

  it('oculta botão de efetivação quando canConfirm é falso ou simulação inviável', () => {
    const onConfirm = vi.fn()
    const { rerender } = render(
      <SimulacaoCard
        simulacao={SIMULACAO_VIAVEL}
        canConfirm={false}
        onConfirm={onConfirm}
      />,
    )

    expect(screen.queryByRole('button', { name: 'Confirmar e efetivar alocação' })).not.toBeInTheDocument()
    expect(screen.getByText(/Perfil somente leitura/i)).toBeInTheDocument()

    rerender(
      <SimulacaoCard
        simulacao={{ ...SIMULACAO_VIAVEL, viavel: false, picoOcupacaoProjetadoPercentual: 120 }}
        canConfirm
        onConfirm={onConfirm}
      />,
    )

    expect(screen.getByText('Inviável')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Confirmar e efetivar alocação' })).not.toBeInTheDocument()
  })
})
