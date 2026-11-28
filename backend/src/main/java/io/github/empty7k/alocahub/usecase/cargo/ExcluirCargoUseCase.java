package io.github.empty7k.alocahub.usecase.cargo;

import io.github.empty7k.alocahub.service.CargoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExcluirCargoUseCase {

    private final CargoService cargoService;

    public void executar(Integer id) {
        cargoService.excluir(id);
    }
}