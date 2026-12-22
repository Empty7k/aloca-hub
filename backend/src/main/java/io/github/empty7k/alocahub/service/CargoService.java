package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.CargoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CargoService {

    private final CargoRepository cargoRepository;

    public CargoEntity criar(CargoEntity cargo) {
        String nome = cargo.getNome().strip();
        if (cargoRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Cargo já existente.");
        }
        cargo.setNome(nome);
        return cargoRepository.save(cargo);
    }

    @Transactional(readOnly = true)
    public CargoEntity buscarPorId(Integer id) {
        return cargoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cargo não encontrado."));
    }

    @Transactional(readOnly = true)
    public Page<CargoEntity> listar(String nome, Pageable pageable) {
        if (nome == null || nome.isBlank()) {
            return cargoRepository.listarAtivos(pageable);
        }
        return cargoRepository.listarAtivosPorNome(nome.strip(), pageable);
    }

    public CargoEntity atualizar(Integer id, CargoEntity novosDados) {
        CargoEntity cargo = buscarPorId(id);
        String nome = novosDados.getNome().strip();

        if (cargoRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoJaExisteException("Cargo já existente.");
        }

        cargo.setNome(nome);
        return cargoRepository.save(cargo);
    }

    public void excluir(Integer id) {
        CargoEntity cargo = buscarPorId(id);
        cargoRepository.delete(cargo);
    }
}
