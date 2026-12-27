export type PerfilUsuario = 'ADMIN' | 'GESTOR' | 'RECRUTADOR' | 'VISUALIZADOR'

export type Senioridade = 'ESTAGIARIO' | 'JUNIOR' | 'PLENO' | 'SENIOR' | 'ESPECIALISTA'

export type StatusColaborador = 'DISPONIVEL' | 'ALOCADO' | 'FERIAS' | 'INATIVO'

export type StatusAlocacao = 'PLANEJADA' | 'ATIVA' | 'ENCERRADA' | 'CANCELADA'

export type StatusVaga = 'ABERTA' | 'EM_ANDAMENTO' | 'FECHADA' | 'CANCELADA'

export type StatusCandidato =
  | 'EM_ANALISE'
  | 'ENTREVISTA'
  | 'APROVADO'
  | 'REPROVADO'
  | 'CONTRATADO'

export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  correlationId?: string
  timestamp?: string
  errors?: Array<{ campo: string; mensagem: string }>
}

export interface PagedModel<T> {
  content: T[]
  page: {
    size: number
    number: number
    totalElements: number
    totalPages: number
  }
}

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresInSeconds: number
}

export interface UsuarioMe {
  id: string
  nome: string
  email: string
  perfil: PerfilUsuario
  ativo: boolean
}

export interface AlocacaoVencendo {
  alocacaoId: string
  colaboradorId: string
  colaboradorNome: string
  empresaId: string
  empresaNomeFantasia: string
  projeto: string
  dataFimPrevista: string
}

export interface DashboardResumo {
  empresasAtivas: number
  candidatosAtivos: number
  colaboradoresAtivos: number
  colaboradoresDisponiveis: number
  colaboradoresAlocados: number
  taxaOcupacaoPercentual: number
  vagasAbertas: number
  alocacoesAtivas: number
  alocacoesPlanejadas: number
  colaboradoresPorSenioridade: Record<string, number>
  candidatosPorStatus: Record<string, number>
  alocacoesProximasVencimento: AlocacaoVencendo[]
  colaboradoresParcialmenteAlocados: number
  colaboradoresTotalmenteAlocados: number
}

export interface Colaborador {
  id: string
  nome: string
  emailCorporativo: string
  telefone: string | null
  cargoId: number
  trilhaId: number | null
  candidatoOrigemId: string | null
  senioridade: Senioridade
  status: StatusColaborador
  dataAdmissao: string
  linguagemIds: number[]
  ocupacaoAtualPercentual: number
}

export interface Empresa {
  id: string
  razaoSocial: string
  nomeFantasia: string
  cnpj: string
  emailContato: string
  telefone: string | null
  cidade: string
  uf: string
  ativa: boolean
}

export interface Alocacao {
  id: string
  colaboradorId: string
  empresaId: string
  projeto: string
  funcao: string
  percentualDedicacao: number
  dataInicio: string
  dataFimPrevista: string | null
  dataFimReal: string | null
  status: StatusAlocacao
  observacoes: string | null
}

export interface Vaga {
  id: string
  empresaId: string
  cargoId: number
  trilhaId: number | null
  titulo: string
  descricao: string | null
  senioridade: Senioridade
  quantidadePosicoes: number
  status: StatusVaga
  dataAbertura: string
  dataFechamento: string | null
  linguagemIds: number[]
}
