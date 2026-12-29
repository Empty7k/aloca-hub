import type {
  AcaoAuditoria,
  EtapaProcessoSeletivo,
  PerfilUsuario,
  Senioridade,
  StatusAlocacao,
  StatusCandidato,
  StatusColaborador,
  StatusVaga,
} from '../types/api'

const dateTimeFormatter = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
})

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

export function formatDateTime(isoDateTime: string | null | undefined): string {
  if (!isoDateTime) return '—'
  const date = new Date(isoDateTime)
  if (Number.isNaN(date.getTime())) return isoDateTime
  return dateTimeFormatter.format(date)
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

export const ETAPA_PROCESSO_LABELS: Record<EtapaProcessoSeletivo, string> = {
  TRIAGEM: 'Triagem',
  ENTREVISTA_RH: 'Entrevista RH',
  TESTE_TECNICO: 'Teste técnico',
  ENTREVISTA_TECNICA: 'Entrevista técnica',
  PROPOSTA: 'Proposta',
  APROVADO: 'Aprovado',
  REPROVADO: 'Reprovado',
  DESISTENTE: 'Desistente',
}

export const ACAO_AUDITORIA_LABELS: Record<AcaoAuditoria, string> = {
  LOGIN_SUCESSO: 'Login sucesso',
  LOGIN_FALHA: 'Login falha',
  TOKEN_REFRESH: 'Refresh token',
  LOGOUT: 'Logout',
  CRIAR: 'Criar',
  ATUALIZAR: 'Atualizar',
  EXCLUIR: 'Excluir',
  ALTERAR_SENHA: 'Alterar senha',
  ALTERAR_STATUS: 'Alterar status',
  ENCERRAR: 'Encerrar',
  CONSULTAR_IA: 'Consultar IA',
  REINDEXAR_IA: 'Reindexar IA',
  EXECUTAR_FERRAMENTA_IA: 'Executar tool IA',
  ACESSO_NEGADO: 'Acesso negado',
  REUSO_REFRESH_TOKEN: 'Reuso de refresh token',
}

export function labelForSenioridade(key: string): string {
  return (SENIORIDADE_LABELS as Record<string, string>)[key] ?? key
}

export function labelForStatusCandidato(key: string): string {
  return (STATUS_CANDIDATO_LABELS as Record<string, string>)[key] ?? key
}
