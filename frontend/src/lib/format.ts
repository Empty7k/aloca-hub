import type {
  PerfilUsuario,
  Senioridade,
  StatusAlocacao,
  StatusCandidato,
  StatusColaborador,
  StatusVaga,
} from '../types/api'

const dateFormatter = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
})

const shortDateFormatter = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: 'short',
})

export function formatDate(isoDate: string | null | undefined): string {
  if (!isoDate) return 'Indeterminado'
  const date = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(date.getTime())) return isoDate
  return dateFormatter.format(date)
}

export function formatShortDate(isoDate: string | null | undefined): string {
  if (!isoDate) return 'Em aberto'
  const date = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(date.getTime())) return isoDate
  return shortDateFormatter.format(date).replace('.', '')
}

export function daysUntil(isoDate: string): number {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const target = new Date(`${isoDate}T00:00:00`)
  return Math.round((target.getTime() - today.getTime()) / (1000 * 60 * 60 * 24))
}

export function formatPercent(value: number): string {
  return `${value.toLocaleString('pt-BR', {
    minimumFractionDigits: Number.isInteger(value) ? 0 : 1,
    maximumFractionDigits: 1,
  })}%`
}

export const PERFIL_LABELS: Record<PerfilUsuario, string> = {
  ADMIN: 'Administrador',
  GESTOR: 'Gestor',
  RECRUTADOR: 'Recrutador',
  VISUALIZADOR: 'Visualizador',
}

export const SENIORIDADE_LABELS: Record<Senioridade, string> = {
  ESTAGIARIO: 'Estagiário',
  JUNIOR: 'Júnior',
  PLENO: 'Pleno',
  SENIOR: 'Sênior',
  ESPECIALISTA: 'Especialista',
}

export const STATUS_COLABORADOR_LABELS: Record<StatusColaborador, string> = {
  DISPONIVEL: 'Disponível',
  ALOCADO: 'Alocado',
  FERIAS: 'Férias',
  INATIVO: 'Inativo',
}

export const STATUS_ALOCACAO_LABELS: Record<StatusAlocacao, string> = {
  PLANEJADA: 'Planejada',
  ATIVA: 'Ativa',
  ENCERRADA: 'Encerrada',
  CANCELADA: 'Cancelada',
}

export const STATUS_VAGA_LABELS: Record<StatusVaga, string> = {
  ABERTA: 'Aberta',
  EM_ANDAMENTO: 'Em andamento',
  FECHADA: 'Fechada',
  CANCELADA: 'Cancelada',
}

export const STATUS_CANDIDATO_LABELS: Record<StatusCandidato, string> = {
  EM_ANALISE: 'Em análise',
  ENTREVISTA: 'Entrevista',
  APROVADO: 'Aprovado',
  REPROVADO: 'Reprovado',
  CONTRATADO: 'Contratado',
}

export function labelForSenioridade(key: string): string {
  return (SENIORIDADE_LABELS as Record<string, string>)[key] ?? key
}

export function labelForStatusCandidato(key: string): string {
  return (STATUS_CANDIDATO_LABELS as Record<string, string>)[key] ?? key
}
