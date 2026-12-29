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
import io.github.empty7k.alocahub.util.CnpjValidatorUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoDataSeederTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CargoRepository cargoRepository;
    @Mock private CursoRepository cursoRepository;
    @Mock private InstituicaoRepository instituicaoRepository;
    @Mock private TrilhaRepository trilhaRepository;
    @Mock private LinguagemRepository linguagemRepository;
    @Mock private EmpresaRepository empresaRepository;
    @Mock private CandidatoRepository candidatoRepository;
    @Mock private ColaboradorRepository colaboradorRepository;
    @Mock private AlocacaoRepository alocacaoRepository;
    @Mock private VagaRepository vagaRepository;
    @Mock private CandidaturaRepository candidaturaRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ObjectProvider<AiIndexacaoService> aiIndexacaoServiceProvider;
    @Mock private TransactionTemplate transactionTemplate;

    private DemoDataSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new DemoDataSeeder(
                usuarioRepository,
                cargoRepository,
                cursoRepository,
                instituicaoRepository,
                trilhaRepository,
                linguagemRepository,
                empresaRepository,
                candidatoRepository,
                colaboradorRepository,
                alocacaoRepository,
                vagaRepository,
                candidaturaRepository,
                passwordEncoder,
                aiIndexacaoServiceProvider,
                transactionTemplate
        );
        ReflectionTestUtils.setField(seeder, "defaultPassword", "Demo@AlocaHub2026!");
        lenient().when(transactionTemplate.execute(any())).thenAnswer(
                inv -> ((TransactionCallback<?>) inv.getArgument(0)).doInTransaction(null)
        );
    }

    @Test
    void deveIgnorarCargaQuandoJaExistemEmpresas() {
        when(empresaRepository.count()).thenReturn(3L);

        seeder.run(new DefaultApplicationArguments());

        verify(usuarioRepository, never()).save(any());
        verify(empresaRepository, never()).save(any());
        verify(vagaRepository, never()).save(any());
        verify(alocacaoRepository, never()).save(any());
    }

    @Test
    void deveSemearTodasAsEntidadesComCnpjsValidosQuandoBaseVazia() {
        when(empresaRepository.count()).thenReturn(0L);
        when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");

        when(trilhaRepository.findAll()).thenReturn(List.of(
                TrilhaEntity.builder().id(1).nome("Backend").descricao("Backend").build(),
                TrilhaEntity.builder().id(2).nome("Fullstack").descricao("Fullstack").build(),
                TrilhaEntity.builder().id(3).nome("Dados").descricao("Dados").build(),
                TrilhaEntity.builder().id(4).nome("QA").descricao("QA").build()
        ));
        when(linguagemRepository.findAll()).thenReturn(List.of(
                LinguagemEntity.builder().id(1).nome("Java").build(),
                LinguagemEntity.builder().id(2).nome("Python").build(),
                LinguagemEntity.builder().id(3).nome("JavaScript").build(),
                LinguagemEntity.builder().id(4).nome("Go").build(),
                LinguagemEntity.builder().id(5).nome("Kotlin").build()
        ));

        lenient().when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(cargoRepository.save(any(CargoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(cursoRepository.save(any(CursoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(instituicaoRepository.save(any(InstituicaoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(empresaRepository.save(any(EmpresaEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(candidatoRepository.save(any(CandidatoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(colaboradorRepository.save(any(ColaboradorEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(alocacaoRepository.save(any(AlocacaoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(vagaRepository.save(any(VagaEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(candidaturaRepository.save(any(CandidaturaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        seeder.run(new DefaultApplicationArguments());

        verify(usuarioRepository, times(4)).save(any(UsuarioEntity.class));
        verify(cargoRepository, times(4)).save(any(CargoEntity.class));
        verify(cursoRepository, times(3)).save(any(CursoEntity.class));
        verify(instituicaoRepository, times(3)).save(any(InstituicaoEntity.class));
        verify(candidatoRepository, times(4)).save(any(CandidatoEntity.class));
        verify(colaboradorRepository, times(4)).save(any(ColaboradorEntity.class));
        verify(alocacaoRepository, times(3)).save(any(AlocacaoEntity.class));
        verify(vagaRepository, times(3)).save(any(VagaEntity.class));
        verify(candidaturaRepository, times(2)).save(any(CandidaturaEntity.class));

        ArgumentCaptor<EmpresaEntity> empresaCaptor = ArgumentCaptor.forClass(EmpresaEntity.class);
        verify(empresaRepository, times(3)).save(empresaCaptor.capture());
        assertThat(empresaCaptor.getAllValues())
                .extracting(EmpresaEntity::getCnpj)
                .allMatch(CnpjValidatorUtil::isValid);
    }

    @Test
    void deveIgnorarFalhaNaReindexacaoSemPropagarExcecao() {
        when(empresaRepository.count()).thenReturn(0L);
        when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");
        when(trilhaRepository.findAll()).thenReturn(List.of());
        when(linguagemRepository.findAll()).thenReturn(List.of());

        lenient().when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(cargoRepository.save(any(CargoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(cursoRepository.save(any(CursoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(instituicaoRepository.save(any(InstituicaoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(empresaRepository.save(any(EmpresaEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(candidatoRepository.save(any(CandidatoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(colaboradorRepository.save(any(ColaboradorEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(alocacaoRepository.save(any(AlocacaoEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(vagaRepository.save(any(VagaEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(candidaturaRepository.save(any(CandidaturaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        AiIndexacaoService indexacaoService = mock(AiIndexacaoService.class);
        when(aiIndexacaoServiceProvider.getIfAvailable()).thenReturn(indexacaoService);
        doThrow(new RuntimeException("Ollama indisponível")).when(indexacaoService).reindexarTudo();

        seeder.run(new DefaultApplicationArguments());

        verify(transactionTemplate, times(1)).execute(any());
        verify(indexacaoService, times(1)).reindexarTudo();
    }
}
