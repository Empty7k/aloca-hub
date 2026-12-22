package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.CargoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CargoServiceTest {

    @Mock
    private CargoRepository cargoRepository;

    @InjectMocks
    private CargoService cargoService;

    @Test
    void deveCriarCargoComNomeNormalizado() {
        CargoEntity entrada = CargoEntity.builder().nome("  Tech Lead  ").build();
        CargoEntity salvo = CargoEntity.builder().id(1).nome("Tech Lead").build();

        when(cargoRepository.existsByNomeIgnoreCase("Tech Lead")).thenReturn(false);
        when(cargoRepository.save(any(CargoEntity.class))).thenReturn(salvo);

        CargoEntity resultado = cargoService.criar(entrada);

        assertThat(resultado.getId()).isEqualTo(1);
        assertThat(resultado.getNome()).isEqualTo("Tech Lead");
        verify(cargoRepository).save(entrada);
    }

    @Test
    void deveLancarConflitoAoCriarCargoDuplicado() {
        CargoEntity entrada = CargoEntity.builder().nome("Dev Java").build();
        when(cargoRepository.existsByNomeIgnoreCase("Dev Java")).thenReturn(true);

        assertThatThrownBy(() -> cargoService.criar(entrada))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Cargo já existente.");
    }

    @Test
    void deveLancarNaoEncontradoAoBuscarCargoInexistente() {
        when(cargoRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cargoService.buscarPorId(99))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Cargo não encontrado.");
    }

    @Test
    void deveListarAtivosSemFiltroOuComFiltro() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<CargoEntity> page = new PageImpl<>(List.of(CargoEntity.builder().id(1).nome("Analista").build()));

        when(cargoRepository.listarAtivos(pageable)).thenReturn(page);
        when(cargoRepository.listarAtivosPorNome("ana", pageable)).thenReturn(page);

        assertThat(cargoService.listar("  ", pageable).getContent()).hasSize(1);
        assertThat(cargoService.listar(" ana ", pageable).getContent()).hasSize(1);

        verify(cargoRepository).listarAtivos(pageable);
        verify(cargoRepository).listarAtivosPorNome("ana", pageable);
    }

    @Test
    void deveAtualizarCargo() {
        CargoEntity existente = CargoEntity.builder().id(1).nome("Antigo").build();
        CargoEntity novosDados = CargoEntity.builder().nome("  Novo  ").build();

        when(cargoRepository.findById(1)).thenReturn(Optional.of(existente));
        when(cargoRepository.existsByNomeIgnoreCaseAndIdNot("Novo", 1)).thenReturn(false);
        when(cargoRepository.save(existente)).thenReturn(existente);

        CargoEntity atualizado = cargoService.atualizar(1, novosDados);

        assertThat(atualizado.getNome()).isEqualTo("Novo");
    }

    @Test
    void deveLancarConflitoAoAtualizarParaNomeExistente() {
        CargoEntity existente = CargoEntity.builder().id(1).nome("Antigo").build();
        CargoEntity novosDados = CargoEntity.builder().nome("Duplicado").build();

        when(cargoRepository.findById(1)).thenReturn(Optional.of(existente));
        when(cargoRepository.existsByNomeIgnoreCaseAndIdNot("Duplicado", 1)).thenReturn(true);

        assertThatThrownBy(() -> cargoService.atualizar(1, novosDados))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Cargo já existente.");
    }

    @Test
    void deveExcluirCargo() {
        CargoEntity existente = CargoEntity.builder().id(1).nome("Dev").build();
        when(cargoRepository.findById(1)).thenReturn(Optional.of(existente));

        cargoService.excluir(1);

        verify(cargoRepository).delete(existente);
    }
}
