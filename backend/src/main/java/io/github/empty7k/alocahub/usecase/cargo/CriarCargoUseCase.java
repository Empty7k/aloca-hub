package io.github.empty7k.alocahub.usecase.cargo;

import io.github.empty7k.alocahub.dto.cargo.CargoRequestDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.mapper.CadastroMapper;
import io.github.empty7k.alocahub.mapper.CargoMapper;
import io.github.empty7k.alocahub.service.CargoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CriarCargoUseCase {

    private final CargoService cargoService;

    public CadastroResponseDTO executar(CargoRequestDTO request) {
        CargoEntity cargoCriado = cargoService.criar(CargoMapper.toEntity(request));
        return CadastroMapper.toCadastroResponseDTO(cargoCriado.getId());
    }
}