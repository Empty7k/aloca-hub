package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.cargo.CargoRequestDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
public final class CargoMapper {

    public static CargoEntity toEntity(CargoRequestDTO request) {
        CargoEntity cargo = new CargoEntity();
        cargo.setNome(request.nome().trim());
        return cargo;
    }

    public static CargoResponseDTO toResponseDTO(CargoEntity cargo) {
    return new CargoResponseDTO(
        cargo.getId(),
        cargo.getNome()
        );
    }
}