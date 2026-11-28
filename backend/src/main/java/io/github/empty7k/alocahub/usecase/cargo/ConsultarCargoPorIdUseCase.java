package io.github.empty7k.alocahub.usecase.cargo;

import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.mapper.CargoMapper;
import io.github.empty7k.alocahub.service.CargoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsultarCargoPorIdUseCase {

    private final CargoService cargoService;

    public CargoResponseDTO executar(Integer id) {
        CargoEntity cargo = cargoService.buscarPorId(id);
        return CargoMapper.toResponseDTO(cargo);
    }
}
