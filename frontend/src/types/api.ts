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

export interface CatalogoItem {
  id: number
  nome: string
}

export interface Instituicao {
  id: number
  nome: string
  cidade: string | null
  uf: string | null
}

export type StatusImportacao = 'PENDENTE' | 'PROCESSANDO' | 'CONCLUIDA' | 'CONCLUIDA_COM_ERROS' | 'FALHOU'

export interface ImportacaoCsvStatus {
  id: number
  nomeArquivo: string
  status: StatusImportacao
  dataRecebimento: string
  dataInicio: string | null
  dataFim: string | null
  totalLinhas: number | null
  totalSucesso: number | null
  totalErros: number | null
}

export interface MatchProfissional {
  id: string
  nome: string
  tipo: string
  senioridade: Senioridade
  trilhaId: number | null
  linguagensEmComum: number[]
  score: number
}

export interface MatchingVagaResponse {
  vagaId: string
  tituloVaga: string
  candidatos: MatchProfissional[]
  colaboradoresDisponiveis: MatchProfissional[]
}

export interface AiFonte {
  documentId: string
  tipo: string
  entidadeId: string
  titulo: string
  score: number | null
  metadados: Record<string, unknown>
}

export interface AiConflitoAlocacao {
  alocacaoId: string
  empresaNome: string
  projeto: string
  funcao: string
  percentualDedicacao: number
  dataInicio: string
  dataFimPrevista: string | null
  status: string
}

export interface AiSimulacaoAlocacao {
  viavel: boolean
  requerConfirmacaoManual: boolean
  efetivada: boolean
  colaboradorId: string
  colaboradorNome: string
  empresaId: string
  empresaNome: string
  projeto: string
  funcao: string
  percentualDedicacao: number
  dataInicio: string
  dataFimPrevista: string | null
  picoOcupacaoAtualPercentual: number
  picoOcupacaoProjetadoPercentual: number
  capacidadeRestanteAposSimulacaoPercentual: number
  alertas: string[]
  conflitos: AiConflitoAlocacao[]
}

export interface AiAskRequest {
  pergunta: string
  tipo?: string | null
  status?: string | null
  topK?: number | null
  habilitarFerramentas?: boolean
}

export interface AiAskResponse {
  resposta: string
  fundamentada: boolean
  fontes: AiFonte[]
  latenciaMs: number
  tokensEntrada: number | null
  tokensSaida: number | null
  tokensTotal: number | null
  ferramentasAcionadas: string[]
  simulacoes: AiSimulacaoAlocacao[]
}

export interface AiReindexacaoResponse {
  colaboradoresIndexados: number
  candidatosIndexados: number
  vagasIndexadas: number
  totalDocumentos: number
  duracaoMs: number
}

export interface AiSimulacaoAlocacaoRequest {
  colaboradorId: string
  empresaId: string
  projeto: string
  funcao: string
  percentualDedicacao: number
  dataInicio: string
  dataFimPrevista: string | null
}

export interface AlocacaoCreateRequest {
  colaboradorId: string
  empresaId: string
  projeto: string
  funcao: string
  percentualDedicacao: number
  dataInicio: string
  dataFimPrevista: string | null
  status?: StatusAlocacao
  observacoes?: string | null
}

export interface EmpresaCreateRequest {
  razaoSocial: string
  nomeFantasia: string
  cnpj: string
  emailContato: string
  telefone?: string | null
  cidade: string
  uf: string
  ativa?: boolean
}

export type EtapaProcessoSeletivo =
  | 'TRIAGEM'
  | 'ENTREVISTA_RH'
  | 'TESTE_TECNICO'
  | 'ENTREVISTA_TECNICA'
  | 'PROPOSTA'
  | 'APROVADO'
  | 'REPROVADO'
  | 'DESISTENTE'

export type AcaoAuditoria =
  | 'LOGIN_SUCESSO'
  | 'LOGIN_FALHA'
  | 'TOKEN_REFRESH'
  | 'LOGOUT'
  | 'CRIAR'
  | 'ATUALIZAR'
  | 'EXCLUIR'
  | 'ALTERAR_SENHA'
  | 'ALTERAR_STATUS'
  | 'ENCERRAR'
  | 'CONSULTAR_IA'
  | 'REINDEXAR_IA'
  | 'EXECUTAR_FERRAMENTA_IA'
  | 'ACESSO_NEGADO'
  | 'REUSO_REFRESH_TOKEN'

export interface Candidato {
  id: string
  nome: string
  email: string
  telefone: string | null
  linkedinUrl: string | null
  senioridade: Senioridade
  status: StatusCandidato
  trilhaId: number | null
  cursoId: number | null
  instituicaoId: number | null
  linguagemIds: number[]
  observacoes: string | null
}

export interface CandidatoCreateRequest {
  nome: string
  email: string
  telefone?: string | null
  linkedinUrl?: string | null
  senioridade: Senioridade
  status?: StatusCandidato
  trilhaId?: number | null
  cursoId?: number | null
  instituicaoId?: number | null
  linguagemIds?: number[]
  observacoes?: string | null
}

export interface Candidatura {
  id: string
  vagaId: string
  candidatoId: string
  etapa: EtapaProcessoSeletivo
  observacoes: string | null
  dataCandidatura: string
}

export interface CandidaturaCreateRequest {
  vagaId: string
  candidatoId: string
  observacoes?: string | null
}

export interface AtualizarEtapaCandidaturaRequest {
  etapa: EtapaProcessoSeletivo
  observacoes?: string | null
}

export interface UsuarioCreateRequest {
  nome: string
  email: string
  senha: string
  perfil: PerfilUsuario
}

export interface UsuarioUpdateRequest {
  nome: string
  email: string
  perfil: PerfilUsuario
  ativo: boolean
}

export interface AuditoriaEvento {
  id: string
  usuarioId: string | null
  acao: AcaoAuditoria
  recurso: string
  recursoId: string | null
  detalhe: string | null
  ipOrigem: string | null
  dataEvento: string
}
