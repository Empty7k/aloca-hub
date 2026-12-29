package io.github.empty7k.alocahub.config;

import io.github.empty7k.alocahub.ai.AiIndexacaoService;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CandidaturaEntity;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CandidaturaRepository;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.CursoRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import io.github.empty7k.alocahub.repository.UsuarioRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@Profile("demo")
@Order(20)
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final CargoRepository cargoRepository;
    private final CursoRepository cursoRepository;
    private final InstituicaoRepository instituicaoRepository;
    private final TrilhaRepository trilhaRepository;
    private final LinguagemRepository linguagemRepository;
    private final EmpresaRepository empresaRepository;
    private final CandidatoRepository candidatoRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final VagaRepository vagaRepository;
    private final CandidaturaRepository candidaturaRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<AiIndexacaoService> aiIndexacaoServiceProvider;
    private final TransactionTemplate transactionTemplate;

    @Value("${alocahub.demo.default-password:Demo@AlocaHub2026!}")
    private String defaultPassword;

    @Override
    public void run(ApplicationArguments args) {
        boolean semeado = Boolean.TRUE.equals(transactionTemplate.execute(status -> semearDadosIniciais()));
        if (!semeado) {
            return;
        }

        AiIndexacaoService indexacaoService = aiIndexacaoServiceProvider.getIfAvailable();
        if (indexacaoService != null) {
            try {
                indexacaoService.reindexarTudo();
            } catch (RuntimeException ex) {
                log.warn("Reindexação vetorial demo ignorada (provedor de embeddings indisponível): {}",
                        ex.getMessage());
            }
        }
    }

    private boolean semearDadosIniciais() {
        if (empresaRepository.count() > 0) {
            log.info("Base já possui empresas cadastradas; carga inicial demo ignorada.");
            return false;
        }

        semearUsuarios();

        CargoEntity cargoEngSoftware = cargoRepository.save(CargoEntity.builder().nome("Engenheiro de Software").build());
        CargoEntity cargoTechLead = cargoRepository.save(CargoEntity.builder().nome("Tech Lead").build());
        CargoEntity cargoEngDados = cargoRepository.save(CargoEntity.builder().nome("Engenheiro de Dados").build());
        CargoEntity cargoQa = cargoRepository.save(CargoEntity.builder().nome("Analista de QA").build());

        CursoEntity cursoCc = cursoRepository.save(CursoEntity.builder().nome("Ciência da Computação").build());
        CursoEntity cursoEs = cursoRepository.save(CursoEntity.builder().nome("Engenharia de Software").build());
        CursoEntity cursoSi = cursoRepository.save(CursoEntity.builder().nome("Sistemas de Informação").build());

        InstituicaoEntity instUsp = instituicaoRepository.save(InstituicaoEntity.builder()
                .nome("Universidade de São Paulo").cidade("São Paulo").uf("SP").build());
        InstituicaoEntity instUfmg = instituicaoRepository.save(InstituicaoEntity.builder()
                .nome("Universidade Federal de Minas Gerais").cidade("Belo Horizonte").uf("MG").build());
        InstituicaoEntity instUfpr = instituicaoRepository.save(InstituicaoEntity.builder()
                .nome("Universidade Federal do Paraná").cidade("Curitiba").uf("PR").build());

        Map<String, TrilhaEntity> trilhas = trilhaRepository.findAll().stream()
                .collect(Collectors.toMap(t -> t.getNome().toLowerCase(Locale.ROOT), Function.identity(), (a, b) -> a));
        Map<String, LinguagemEntity> linguagens = linguagemRepository.findAll().stream()
                .collect(Collectors.toMap(l -> l.getNome().toLowerCase(Locale.ROOT), Function.identity(), (a, b) -> a));

        TrilhaEntity trilhaBackend = trilhas.get("backend");
        TrilhaEntity trilhaFullstack = trilhas.get("fullstack");
        TrilhaEntity trilhaDados = trilhas.get("dados");
        TrilhaEntity trilhaQa = trilhas.get("qa");

        LinguagemEntity java = linguagens.get("java");
        LinguagemEntity python = linguagens.get("python");
        LinguagemEntity javascript = linguagens.get("javascript");
        LinguagemEntity go = linguagens.get("go");
        LinguagemEntity kotlin = linguagens.get("kotlin");

        EmpresaEntity empresaHorizon = empresaRepository.save(EmpresaEntity.builder()
                .razaoSocial("Horizon Sistemas S.A.")
                .nomeFantasia("Horizon Tech")
                .cnpj("11222333000181")
                .emailContato("rh@horizontech.example")
                .telefone("1130001001")
                .cidade("São Paulo")
                .uf("SP")
                .ativa(true)
                .build());

        EmpresaEntity empresaVertex = empresaRepository.save(EmpresaEntity.builder()
                .razaoSocial("Vertex Pagamentos Digitais LTDA")
                .nomeFantasia("Vertex Pay")
                .cnpj("19131243000197")
                .emailContato("engenharia@vertexpay.example")
                .telefone("3130002002")
                .cidade("Belo Horizonte")
                .uf("MG")
                .ativa(true)
                .build());

        EmpresaEntity empresaAurora = empresaRepository.save(EmpresaEntity.builder()
                .razaoSocial("Aurora Dados & Analytics LTDA")
                .nomeFantasia("Aurora Data")
                .cnpj("11444777000161")
                .emailContato("talentos@auroradata.example")
                .telefone("4130003003")
                .cidade("Curitiba")
                .uf("PR")
                .ativa(true)
                .build());

        CandidatoEntity candAna = candidatoRepository.save(CandidatoEntity.builder()
                .nome("Ana Beatriz Mendes")
                .email("ana.mendes@demo.alocahub.local")
                .telefone("11991000001")
                .linkedinUrl("https://linkedin.com/in/ana-mendes-demo")
                .senioridade(Senioridade.SENIOR)
                .status(StatusCandidato.ENTREVISTA)
                .trilha(trilhaBackend)
                .curso(cursoEs)
                .instituicao(instUsp)
                .linguagens(setNaoNulos(java, kotlin))
                .observacoes("Experiência com microsserviços Spring Boot e mensageria.")
                .build());

        CandidatoEntity candBruno = candidatoRepository.save(CandidatoEntity.builder()
                .nome("Bruno Henrique Souza")
                .email("bruno.souza@demo.alocahub.local")
                .telefone("31991000002")
                .linkedinUrl("https://linkedin.com/in/bruno-souza-demo")
                .senioridade(Senioridade.PLENO)
                .status(StatusCandidato.APROVADO)
                .trilha(trilhaBackend)
                .curso(cursoCc)
                .instituicao(instUfmg)
                .linguagens(setNaoNulos(java, go))
                .observacoes("Aprovado no desafio técnico de APIs REST.")
                .build());

        candidatoRepository.save(CandidatoEntity.builder()
                .nome("Camila Ferreira Lima")
                .email("camila.lima@demo.alocahub.local")
                .telefone("41991000003")
                .linkedinUrl("https://linkedin.com/in/camila-lima-demo")
                .senioridade(Senioridade.PLENO)
                .status(StatusCandidato.EM_ANALISE)
                .trilha(trilhaDados)
                .curso(cursoSi)
                .instituicao(instUfpr)
                .linguagens(setNaoNulos(python))
                .observacoes("Foco em pipelines ETL e modelagem analítica.")
                .build());

        CandidatoEntity candDiego = candidatoRepository.save(CandidatoEntity.builder()
                .nome("Diego Oliveira Santos")
                .email("diego.santos@demo.alocahub.local")
                .telefone("11991000004")
                .linkedinUrl("https://linkedin.com/in/diego-santos-demo")
                .senioridade(Senioridade.SENIOR)
                .status(StatusCandidato.CONTRATADO)
                .trilha(trilhaFullstack)
                .curso(cursoCc)
                .instituicao(instUsp)
                .linguagens(setNaoNulos(java, javascript))
                .observacoes("Contratado após processo seletivo interno.")
                .build());

        LocalDate hoje = LocalDate.now();

        ColaboradorEntity colabDiego = colaboradorRepository.save(ColaboradorEntity.builder()
                .nome("Diego Oliveira Santos")
                .emailCorporativo("diego.santos@alocahub.local")
                .telefone("11992000001")
                .cargo(cargoTechLead)
                .trilha(trilhaFullstack)
                .candidatoOrigem(candDiego)
                .senioridade(Senioridade.SENIOR)
                .status(StatusColaborador.ALOCADO)
                .dataAdmissao(hoje.minusMonths(10))
                .linguagens(setNaoNulos(java, javascript))
                .build());

        ColaboradorEntity colabFernanda = colaboradorRepository.save(ColaboradorEntity.builder()
                .nome("Fernanda Costa Ribeiro")
                .emailCorporativo("fernanda.ribeiro@alocahub.local")
                .telefone("31992000002")
                .cargo(cargoEngDados)
                .trilha(trilhaDados)
                .senioridade(Senioridade.PLENO)
                .status(StatusColaborador.ALOCADO)
                .dataAdmissao(hoje.minusMonths(8))
                .linguagens(setNaoNulos(python))
                .build());

        colaboradorRepository.save(ColaboradorEntity.builder()
                .nome("Gabriel Martins Rocha")
                .emailCorporativo("gabriel.rocha@alocahub.local")
                .telefone("11992000003")
                .cargo(cargoEngSoftware)
                .trilha(trilhaBackend)
                .senioridade(Senioridade.SENIOR)
                .status(StatusColaborador.DISPONIVEL)
                .dataAdmissao(hoje.minusMonths(14))
                .linguagens(setNaoNulos(java, go))
                .build());

        colaboradorRepository.save(ColaboradorEntity.builder()
                .nome("Helena Duarte Alves")
                .emailCorporativo("helena.alves@alocahub.local")
                .telefone("41992000004")
                .cargo(cargoQa)
                .trilha(trilhaQa)
                .senioridade(Senioridade.PLENO)
                .status(StatusColaborador.DISPONIVEL)
                .dataAdmissao(hoje.minusMonths(5))
                .linguagens(setNaoNulos(javascript, python))
                .build());

        // Alocação ativa vencendo em 15 dias (visível nos alertas do dashboard)
        alocacaoRepository.save(AlocacaoEntity.builder()
                .colaborador(colabDiego)
                .empresa(empresaHorizon)
                .projeto("Plataforma de Onboarding")
                .funcao("Tech Lead")
                .percentualDedicacao(100)
                .dataInicio(hoje.minusDays(75))
                .dataFimPrevista(hoje.plusDays(15))
                .status(StatusAlocacao.ATIVA)
                .observacoes("Renovação contratual em avaliação.")
                .build());

        // Planejamento temporal: 60% ativa + 40% planejada (soma <= 100%)
        alocacaoRepository.save(AlocacaoEntity.builder()
                .colaborador(colabFernanda)
                .empresa(empresaAurora)
                .projeto("Data Lake Corporativo")
                .funcao("Engenheira de Dados")
                .percentualDedicacao(60)
                .dataInicio(hoje.minusDays(40))
                .dataFimPrevista(hoje.plusDays(90))
                .status(StatusAlocacao.ATIVA)
                .build());

        alocacaoRepository.save(AlocacaoEntity.builder()
                .colaborador(colabFernanda)
                .empresa(empresaVertex)
                .projeto("Motor Antifraude v2")
                .funcao("Consultora de Dados")
                .percentualDedicacao(40)
                .dataInicio(hoje.plusDays(5))
                .dataFimPrevista(hoje.plusDays(120))
                .status(StatusAlocacao.PLANEJADA)
                .build());

        vagaRepository.save(VagaEntity.builder()
                .empresa(empresaAurora)
                .cargo(cargoEngDados)
                .trilha(trilhaDados)
                .titulo("Engenheiro(a) de Dados Pleno")
                .descricao("Construção de pipelines distribuídos e governança de dados.")
                .senioridade(Senioridade.PLENO)
                .quantidadePosicoes(1)
                .status(StatusVaga.ABERTA)
                .dataAbertura(hoje.minusDays(5))
                .linguagens(setNaoNulos(python))
                .build());

        VagaEntity vagaBackend = vagaRepository.save(VagaEntity.builder()
                .empresa(empresaVertex)
                .cargo(cargoEngSoftware)
                .trilha(trilhaBackend)
                .titulo("Pessoa Desenvolvedora Java Sênior")
                .descricao("Evolução da plataforma de liquidação instantânea em Spring Boot.")
                .senioridade(Senioridade.SENIOR)
                .quantidadePosicoes(2)
                .status(StatusVaga.EM_ANDAMENTO)
                .dataAbertura(hoje.minusDays(12))
                .linguagens(setNaoNulos(java, go))
                .build());

        vagaRepository.save(VagaEntity.builder()
                .empresa(empresaHorizon)
                .cargo(cargoTechLead)
                .trilha(trilhaFullstack)
                .titulo("Tech Lead Fullstack")
                .descricao("Liderança técnica de squad de produto.")
                .senioridade(Senioridade.SENIOR)
                .quantidadePosicoes(1)
                .status(StatusVaga.FECHADA)
                .dataAbertura(hoje.minusDays(45))
                .dataFechamento(hoje.minusDays(10))
                .linguagens(setNaoNulos(java, javascript))
                .build());

        candidaturaRepository.save(CandidaturaEntity.builder()
                .vaga(vagaBackend)
                .candidato(candAna)
                .etapa(EtapaProcessoSeletivo.ENTREVISTA_TECNICA)
                .observacoes("Ótimo domínio em Spring Security e observabilidade.")
                .build());

        candidaturaRepository.save(CandidaturaEntity.builder()
                .vaga(vagaBackend)
                .candidato(candBruno)
                .etapa(EtapaProcessoSeletivo.APROVADO)
                .observacoes("Aguardando alinhamento de data de início.")
                .build());

        log.info("Carga inicial demo concluída com sucesso (empresas, vagas, candidatos, colaboradores, alocações e usuários).");
        return true;
    }

    private void semearUsuarios() {
        criarUsuarioSeAusente("Admin Demo", "admin@demo.alocahub.local", PerfilUsuario.ADMIN);
        criarUsuarioSeAusente("Gestor Demo", "gestor@demo.alocahub.local", PerfilUsuario.GESTOR);
        criarUsuarioSeAusente("Recrutador Demo", "recrutador@demo.alocahub.local", PerfilUsuario.RECRUTADOR);
        criarUsuarioSeAusente("Visualizador Demo", "viewer@demo.alocahub.local", PerfilUsuario.VISUALIZADOR);
    }

    private void criarUsuarioSeAusente(String nome, String email, PerfilUsuario perfil) {
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        usuarioRepository.save(UsuarioEntity.builder()
                .nome(nome)
                .email(email)
                .senhaHash(passwordEncoder.encode(defaultPassword))
                .perfil(perfil)
                .ativo(true)
                .build());
    }

    private Set<LinguagemEntity> setNaoNulos(LinguagemEntity... itens) {
        return Arrays.stream(itens)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
    }
}
