package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.cargo.CargoRequestDTO;
import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;

public final class CargoMapper {

    private CargoMapper() {
    }

    public static CargoEntity toEntity(CargoRequestDTO request) {
        return CargoEntity.builder()
                .nome(request.nome().strip())
                .build();
    }

    public static CargoResponseDTO toResponseDTO(CargoEntity cargo) {
        return new CargoResponseDTO(
                cargo.getId(),
                cargo.getNome()
        );
    }
}
