import type {
  AiAskRequest,
  AiAskResponse,
  AiSimulacaoAlocacao,
  AiSimulacaoAlocacaoRequest,
  Alocacao,
  AuditoriaEvento,
  Candidato,
  Candidatura,
  CatalogoItem,
  Colaborador,
  DashboardResumo,
  Empresa,
  Instituicao,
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

export const PREVIEW_CARGOS: CatalogoItem[] = [
  { id: 1, nome: 'Pessoa Desenvolvedora Backend' },
  { id: 2, nome: 'Tech Lead' },
  { id: 3, nome: 'Engenheiro(a) de Dados' },
  { id: 4, nome: 'Pessoa Desenvolvedora Fullstack' },
]

export const PREVIEW_TRILHAS: CatalogoItem[] = [
  { id: 2, nome: 'Backend' },
  { id: 3, nome: 'Fullstack' },
  { id: 5, nome: 'Cloud & DevOps' },
  { id: 7, nome: 'Dados & Analytics' },
]

export const PREVIEW_LINGUAGENS: CatalogoItem[] = [
  { id: 4, nome: 'Java' },
  { id: 5, nome: 'TypeScript' },
  { id: 10, nome: 'Python' },
  { id: 13, nome: 'Go' },
]

export const PREVIEW_CURSOS: CatalogoItem[] = [
  { id: 1, nome: 'Ciência da Computação' },
  { id: 2, nome: 'Engenharia de Software' },
  { id: 3, nome: 'Sistemas de Informação' },
]

export const PREVIEW_INSTITUICOES: Instituicao[] = [
  { id: 1, nome: 'Universidade de São Paulo', cidade: 'São Paulo', uf: 'SP' },
  { id: 2, nome: 'Universidade Federal de Minas Gerais', cidade: 'Belo Horizonte', uf: 'MG' },
]

export function getPreviewSimulacao(req: AiSimulacaoAlocacaoRequest): AiSimulacaoAlocacao {
  const colab = PREVIEW_COLABORADORES.find((c) => c.id === req.colaboradorId) ?? PREVIEW_COLABORADORES[2]
  const emp = PREVIEW_EMPRESAS.find((e) => e.id === req.empresaId) ?? PREVIEW_EMPRESAS[1]
  const picoAtual = colab.ocupacaoAtualPercentual
  const picoProjetado = picoAtual + req.percentualDedicacao
  const viavel = emp.ativa && colab.status !== 'INATIVO' && picoProjetado <= 100
  const alertas: string[] = []
  if (picoProjetado > 100) {
    alertas.push(
      `Conflito de capacidade: o pico projetado (${picoProjetado}%) excede o limite de 100% no período informado.`,
    )
  } else if (picoProjetado >= 90) {
    alertas.push(`Atenção: o colaborador ficará com alta ocupação (${picoProjetado}%).`)
  }
  if (!req.dataFimPrevista) {
    alertas.push('Alocação sem data fim prevista: compromete capacidade por tempo indeterminado.')
  }

  return {
    viavel,
    requerConfirmacaoManual: true,
    efetivada: false,
    colaboradorId: colab.id,
    colaboradorNome: colab.nome,
    empresaId: emp.id,
    empresaNome: emp.nomeFantasia,
    projeto: req.projeto,
    funcao: req.funcao,
    percentualDedicacao: req.percentualDedicacao,
    dataInicio: req.dataInicio,
    dataFimPrevista: req.dataFimPrevista,
    picoOcupacaoAtualPercentual: picoAtual,
    picoOcupacaoProjetadoPercentual: picoProjetado,
    capacidadeRestanteAposSimulacaoPercentual: Math.max(0, 100 - picoProjetado),
    alertas,
    conflitos: [],
  }
}

export function getPreviewAiAsk(req: AiAskRequest): AiAskResponse {
  const normalized = req.pergunta.toLowerCase()
  const foraDoDominio =
    normalized.includes('bolo') || normalized.includes('receita') || normalized.includes('clima')

  if (foraDoDominio) {
    return {
      resposta:
        'Não foram encontrados registros relevantes na base do AlocaHub para responder com segurança. Reformule a pergunta com foco em colaboradores, vagas ou disponibilidade.',
      fundamentada: false,
      fontes: [],
      latenciaMs: 92,
      tokensEntrada: 68,
      tokensSaida: 28,
      tokensTotal: 96,
      ferramentasAcionadas: [],
      simulacoes: [],
    }
  }

  const querSimular = normalized.includes('simul')
  const simulacoes =
    querSimular && req.habilitarFerramentas !== false
      ? [
          getPreviewSimulacao({
            colaboradorId: PREVIEW_COLABORADORES[2].id,
            empresaId: PREVIEW_EMPRESAS[1].id,
            projeto: 'Motor de Liquidação v2',
            funcao: 'Engenheiro Backend Java',
            percentualDedicacao: 60,
            dataInicio: addDaysIso(7),
            dataFimPrevista: addDaysIso(97),
          }),
        ]
      : []

  return {
    resposta:
      'No modo preview local, Gabriel Martins Rocha (Sênior, trilha Backend, Java e Go) está 100% disponível no bench e atende aos critérios solicitados.',
    fundamentada: true,
    fontes: [
      {
        documentId: 'preview-doc-gabriel',
        tipo: 'COLABORADOR',
        entidadeId: PREVIEW_COLABORADORES[2].id,
        titulo: PREVIEW_COLABORADORES[2].nome,
        score: 0.91,
        metadados: {
          senioridade: 'SENIOR',
          status: 'DISPONIVEL',
          trilha: 'Backend',
          ocupacaoPercentual: 0,
        },
      },
      {
        documentId: 'preview-doc-vaga-java',
        tipo: 'VAGA',
        entidadeId: PREVIEW_VAGAS[1].id,
        titulo: PREVIEW_VAGAS[1].titulo,
        score: 0.84,
        metadados: {
          senioridade: 'SENIOR',
          status: 'EM_ANDAMENTO',
          trilha: 'Backend',
        },
      },
    ],
    latenciaMs: 184,
    tokensEntrada: 210,
    tokensSaida: 64,
    tokensTotal: 274,
    ferramentasAcionadas:
      req.habilitarFerramentas === false
        ? []
        : querSimular
          ? ['consultarDisponibilidadeColaborador', 'simularAlocacao']
          : ['consultarDisponibilidadeColaborador'],
    simulacoes,
  }
}

export const PREVIEW_CANDIDATOS: Candidato[] = [
  {
    id: '55555555-5555-5555-5555-555555555501',
    nome: 'Camila Freitas Lima',
    email: 'camila.freitas@example.com',
    telefone: '11981001101',
    linkedinUrl: 'https://linkedin.com/in/camila-freitas-demo',
    senioridade: 'SENIOR',
    status: 'APROVADO',
    trilhaId: 2,
    cursoId: 1,
    instituicaoId: 1,
    linguagemIds: [4, 13],
    observacoes: 'Excelente desempenho em arquitetura de microsserviços.',
  },
  {
    id: '55555555-5555-5555-5555-555555555502',
    nome: 'Rafael Nogueira Dias',
    email: 'rafael.dias@example.com',
    telefone: '31981001102',
    linkedinUrl: 'https://linkedin.com/in/rafael-dias-demo',
    senioridade: 'PLENO',
    status: 'ENTREVISTA',
    trilhaId: 7,
    cursoId: 2,
    instituicaoId: 2,
    linguagemIds: [10],
    observacoes: 'Experiência sólida com pipelines de dados e SQL.',
  },
  {
    id: '55555555-5555-5555-5555-555555555503',
    nome: 'Beatriz Mendes Carvalho',
    email: 'beatriz.carvalho@example.com',
    telefone: null,
    linkedinUrl: null,
    senioridade: 'JUNIOR',
    status: 'EM_ANALISE',
    trilhaId: 3,
    cursoId: 3,
    instituicaoId: 1,
    linguagemIds: [5],
    observacoes: null,
  },
]

export const PREVIEW_CANDIDATURAS: Candidatura[] = [
  {
    id: '66666666-6666-6666-6666-666666666601',
    vagaId: PREVIEW_VAGAS[1].id,
    candidatoId: PREVIEW_CANDIDATOS[0].id,
    etapa: 'PROPOSTA',
    observacoes: 'Proposta enviada, aguardando retorno até sexta.',
    dataCandidatura: `${addDaysIso(-9)}T14:30:00`,
  },
  {
    id: '66666666-6666-6666-6666-666666666602',
    vagaId: PREVIEW_VAGAS[0].id,
    candidatoId: PREVIEW_CANDIDATOS[1].id,
    etapa: 'ENTREVISTA_TECNICA',
    observacoes: 'Agendada com liderança de dados.',
    dataCandidatura: `${addDaysIso(-4)}T10:15:00`,
  },
  {
    id: '66666666-6666-6666-6666-666666666603',
    vagaId: PREVIEW_VAGAS[1].id,
    candidatoId: PREVIEW_CANDIDATOS[2].id,
    etapa: 'TRIAGEM',
    observacoes: null,
    dataCandidatura: `${addDaysIso(-1)}T16:45:00`,
  },
]

export const PREVIEW_USUARIOS: UsuarioMe[] = [
  PREVIEW_USER,
  {
    id: '00000000-0000-0000-0000-000000000002',
    nome: 'Gestor Demo',
    email: 'gestor@demo.alocahub.local',
    perfil: 'GESTOR',
    ativo: true,
  },
  {
    id: '00000000-0000-0000-0000-000000000003',
    nome: 'Recrutador Demo',
    email: 'recrutador@demo.alocahub.local',
    perfil: 'RECRUTADOR',
    ativo: true,
  },
  {
    id: '00000000-0000-0000-0000-000000000004',
    nome: 'Visualizador Demo',
    email: 'viewer@demo.alocahub.local',
    perfil: 'VISUALIZADOR',
    ativo: true,
  },
]

export const PREVIEW_AUDITORIA: AuditoriaEvento[] = [
  {
    id: '77777777-7777-7777-7777-777777777701',
    usuarioId: PREVIEW_USUARIOS[1].id,
    acao: 'CONSULTAR_IA',
    recurso: 'AI_RAG',
    recursoId: null,
    detalhe: 'Consulta RAG (fundamentada=true, fontes=2, ferramentas=1, latenciaMs=184, tokensTotal=274)',
    ipOrigem: '127.0.0.1',
    dataEvento: `${addDaysIso(0)}T09:15:00`,
  },
  {
    id: '77777777-7777-7777-7777-777777777702',
    usuarioId: PREVIEW_USUARIOS[3].id,
    acao: 'EXECUTAR_FERRAMENTA_IA',
    recurso: 'AI_TOOL',
    recursoId: 'simularAlocacao',
    detalhe: 'Acesso negado para perfil sem permissão',
    ipOrigem: '127.0.0.1',
    dataEvento: `${addDaysIso(0)}T09:12:00`,
  },
  {
    id: '77777777-7777-7777-7777-777777777703',
    usuarioId: PREVIEW_USUARIOS[0].id,
    acao: 'LOGIN_SUCESSO',
    recurso: 'AUTH',
    recursoId: PREVIEW_USUARIOS[0].id,
    detalhe: 'Autenticação JWT realizada com sucesso.',
    ipOrigem: '127.0.0.1',
    dataEvento: `${addDaysIso(0)}T09:00:00`,
  },
]
