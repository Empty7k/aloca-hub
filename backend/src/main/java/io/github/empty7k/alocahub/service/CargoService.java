package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
@RequiredArgsConstructor
public class CargoService {

    private final CargoRepository cargoRepository;

    public CargoEntity criar(CargoEntity cargo) {
        validarNomeDisponivel(cargo.getNome());
        return cargoRepository.save(cargo);
    }

    public CargoEntity buscarPorId(Integer id) {
    return cargoRepository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException(
                    "Cargo não encontrado"
            ));
    }

    public Page<CargoEntity> listar(Pageable pageable) {
    return cargoRepository.listarAtivos(pageable);
    }

    public CargoEntity atualizar(Integer id, String nome) {
        CargoEntity cargo = buscarPorId(id);

        String nomeNormalizado = nome.trim();

        validarNomeDisponivelParaAtualizacao(nomeNormalizado, id);

        cargo.setNome(nomeNormalizado);

        return cargoRepository.save(cargo);
    }

    public void excluir(Integer id) {
        CargoEntity cargo = buscarPorId(id);
        cargoRepository.delete(cargo);
    }

    private void validarNomeDisponivel(String nome) {
        if (cargoRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Cargo já existente");
        }
    }

    private void validarNomeDisponivelParaAtualizacao(String nome, Integer id) {
        if (cargoRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoJaExisteException("Cargo já existente");
        }
    }
}