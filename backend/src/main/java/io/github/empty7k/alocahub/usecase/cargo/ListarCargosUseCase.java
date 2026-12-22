package io.github.empty7k.alocahub.usecase.cargo;

import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.mapper.CargoMapper;
import io.github.empty7k.alocahub.service.CargoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListarCargosUseCase {

    private final CargoService cargoService;

    public Page<CargoResponseDTO> executar(String nome, Pageable pageable) {
        Page<CargoEntity> cargos = cargoService.listar(nome, pageable);
        return cargos.map(CargoMapper::toResponseDTO);
    }
}
