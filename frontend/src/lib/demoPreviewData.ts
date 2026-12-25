import type {
  Alocacao,
  Colaborador,
  DashboardResumo,
  Empresa,
  UsuarioMe,
  Vaga,
} from '../types/api'

function addDaysIso(offsetDays: number): string {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  return d.toISOString().slice(0, 10)
}

export const PREVIEW_USER: UsuarioMe = {
  id: '00000000-0000-0000-0000-000000000001',
  nome: 'Admin Demo',
  email: 'admin@demo.alocahub.local',
  perfil: 'ADMIN',
  ativo: true,
}

export const PREVIEW_EMPRESAS: Empresa[] = [
  {
    id: '11111111-1111-1111-1111-111111111101',
    razaoSocial: 'Horizon Sistemas S.A.',
    nomeFantasia: 'Horizon Tech',
    cnpj: '11222333000181',
    emailContato: 'rh@horizontech.example',
    telefone: '1130001001',
    cidade: 'São Paulo',
    uf: 'SP',
    ativa: true,
  },
  {
    id: '11111111-1111-1111-1111-111111111102',
    razaoSocial: 'Vertex Pagamentos Digitais LTDA',
    nomeFantasia: 'Vertex Pay',
    cnpj: '19131243000197',
    emailContato: 'engenharia@vertexpay.example',
    telefone: '3130002002',
    cidade: 'Belo Horizonte',
    uf: 'MG',
    ativa: true,
  },
  {
    id: '11111111-1111-1111-1111-111111111103',
    razaoSocial: 'Aurora Dados & Analytics LTDA',
    nomeFantasia: 'Aurora Data',
    cnpj: '11444777000161',
    emailContato: 'talentos@auroradata.example',
    telefone: '4130003003',
    cidade: 'Curitiba',
    uf: 'PR',
    ativa: true,
  },
]

export const PREVIEW_COLABORADORES: Colaborador[] = [
  {
    id: '22222222-2222-2222-2222-222222222201',
    nome: 'Diego Oliveira Santos',
    emailCorporativo: 'diego.santos@alocahub.local',
    telefone: '11992000001',
    cargoId: 2,
    trilhaId: 3,
    candidatoOrigemId: null,
    senioridade: 'SENIOR',
    status: 'ALOCADO',
    dataAdmissao: addDaysIso(-300),
    linguagemIds: [4, 5],
    ocupacaoAtualPercentual: 100,
  },
  {
    id: '22222222-2222-2222-2222-222222222202',
    nome: 'Fernanda Costa Ribeiro',
    emailCorporativo: 'fernanda.ribeiro@alocahub.local',
    telefone: '31992000002',
    cargoId: 3,
    trilhaId: 7,
    candidatoOrigemId: null,
    senioridade: 'PLENO',
    status: 'ALOCADO',
    dataAdmissao: addDaysIso(-240),
    linguagemIds: [10],
    ocupacaoAtualPercentual: 60,
  },
  {
    id: '22222222-2222-2222-2222-222222222203',
    nome: 'Gabriel Martins Rocha',
    emailCorporativo: 'gabriel.rocha@alocahub.local',
    telefone: '11992000003',
    cargoId: 1,
    trilhaId: 2,
    candidatoOrigemId: null,
    senioridade: 'SENIOR',
    status: 'DISPONIVEL',
    dataAdmissao: addDaysIso(-420),
    linguagemIds: [4, 13],
    ocupacaoAtualPercentual: 0,
  },
  {
    id: '22222222-2222-2222-2222-222222222204',
    nome: 'Helena Duarte Alves',
    emailCorporativo: 'helena.alves@alocahub.local',
    telefone: '41992000004',
    cargoId: 4,
    trilhaId: 5,
    candidatoOrigemId: null,
    senioridade: 'PLENO',
    status: 'DISPONIVEL',
    dataAdmissao: addDaysIso(-150),
    linguagemIds: [5, 10],
    ocupacaoAtualPercentual: 0,
  },
]

export const PREVIEW_ALOCACOES: Alocacao[] = [
  {
    id: '33333333-3333-3333-3333-333333333301',
    colaboradorId: PREVIEW_COLABORADORES[0].id,
    empresaId: PREVIEW_EMPRESAS[0].id,
    projeto: 'Plataforma de Onboarding',
    funcao: 'Tech Lead',
    percentualDedicacao: 100,
    dataInicio: addDaysIso(-75),
    dataFimPrevista: addDaysIso(15),
    dataFimReal: null,
    status: 'ATIVA',
    observacoes: 'Renovação contratual em avaliação.',
  },
  {
    id: '33333333-3333-3333-3333-333333333302',
    colaboradorId: PREVIEW_COLABORADORES[1].id,
    empresaId: PREVIEW_EMPRESAS[2].id,
    projeto: 'Data Lake Corporativo',
    funcao: 'Engenheira de Dados',
    percentualDedicacao: 60,
    dataInicio: addDaysIso(-40),
    dataFimPrevista: addDaysIso(90),
    dataFimReal: null,
    status: 'ATIVA',
    observacoes: null,
  },
  {
    id: '33333333-3333-3333-3333-333333333303',
    colaboradorId: PREVIEW_COLABORADORES[1].id,
    empresaId: PREVIEW_EMPRESAS[1].id,
    projeto: 'Motor Antifraude v2',
    funcao: 'Consultora de Dados',
    percentualDedicacao: 40,
    dataInicio: addDaysIso(5),
    dataFimPrevista: addDaysIso(120),
    dataFimReal: null,
    status: 'PLANEJADA',
    observacoes: null,
  },
]

export const PREVIEW_VAGAS: Vaga[] = [
  {
    id: '44444444-4444-4444-4444-444444444401',
    empresaId: PREVIEW_EMPRESAS[2].id,
    cargoId: 3,
    trilhaId: 7,
    titulo: 'Engenheiro(a) de Dados Pleno',
    descricao: 'Construção de pipelines distribuídos e governança de dados.',
    senioridade: 'PLENO',
    quantidadePosicoes: 1,
    status: 'ABERTA',
    dataAbertura: addDaysIso(-5),
    dataFechamento: null,
    linguagemIds: [10],
  },
  {
    id: '44444444-4444-4444-4444-444444444402',
    empresaId: PREVIEW_EMPRESAS[1].id,
    cargoId: 1,
    trilhaId: 2,
    titulo: 'Pessoa Desenvolvedora Java Sênior',
    descricao: 'Evolução da plataforma de liquidação instantânea em Spring Boot.',
    senioridade: 'SENIOR',
    quantidadePosicoes: 2,
    status: 'EM_ANDAMENTO',
    dataAbertura: addDaysIso(-12),
    dataFechamento: null,
    linguagemIds: [4, 13],
  },
  {
    id: '44444444-4444-4444-4444-444444444403',
    empresaId: PREVIEW_EMPRESAS[0].id,
    cargoId: 2,
    trilhaId: 3,
    titulo: 'Tech Lead Fullstack',
    descricao: 'Liderança técnica de squad de produto.',
    senioridade: 'SENIOR',
    quantidadePosicoes: 1,
    status: 'FECHADA',
    dataAbertura: addDaysIso(-45),
    dataFechamento: addDaysIso(-10),
    linguagemIds: [4, 5],
  },
]

export function getPreviewDashboard(diasAviso: number): DashboardResumo {
  const vencendo =
    diasAviso >= 15
      ? [
          {
            alocacaoId: PREVIEW_ALOCACOES[0].id,
            colaboradorId: PREVIEW_COLABORADORES[0].id,
            colaboradorNome: PREVIEW_COLABORADORES[0].nome,
            empresaId: PREVIEW_EMPRESAS[0].id,
            empresaNomeFantasia: PREVIEW_EMPRESAS[0].nomeFantasia,
            projeto: PREVIEW_ALOCACOES[0].projeto,
            dataFimPrevista: PREVIEW_ALOCACOES[0].dataFimPrevista ?? addDaysIso(15),
          },
        ]
      : []

  return {
    empresasAtivas: 3,
    candidatosAtivos: 4,
    colaboradoresAtivos: 4,
    colaboradoresDisponiveis: 2,
    colaboradoresAlocados: 2,
    taxaOcupacaoPercentual: 50.0,
    vagasAbertas: 2,
    alocacoesAtivas: 2,
    alocacoesPlanejadas: 1,
    colaboradoresPorSenioridade: {
      SENIOR: 2,
      PLENO: 2,
    },
    candidatosPorStatus: {
      EM_ANALISE: 1,
      ENTREVISTA: 1,
      APROVADO: 1,
      CONTRATADO: 1,
    },
    alocacoesProximasVencimento: vencendo,
    colaboradoresParcialmenteAlocados: 1,
    colaboradoresTotalmenteAlocados: 1,
  }
}
