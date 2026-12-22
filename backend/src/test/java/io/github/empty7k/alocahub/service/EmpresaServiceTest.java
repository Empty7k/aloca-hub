package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.empresa.EmpresaRequestDTO;
import io.github.empty7k.alocahub.dto.empresa.EmpresaResponseDTO;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private EmpresaService empresaService;

    @Test
    void deveCriarEmpresaSanitizandoCnpjEUf() {
        EmpresaRequestDTO request = new EmpresaRequestDTO(
                "  Acme Ltda  ", " Acme ", "11.222.333/0001-81",
                "Contato@Acme.com", "11999990000", "São Paulo", "sp", true);

        when(empresaRepository.existsByCnpj("11222333000181")).thenReturn(false);
        when(empresaRepository.save(any(EmpresaEntity.class))).thenAnswer(inv -> {
            EmpresaEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        EmpresaResponseDTO criada = empresaService.criar(request);

        assertThat(criada.cnpj()).isEqualTo("11222333000181");
        assertThat(criada.uf()).isEqualTo("SP");
        assertThat(criada.emailContato()).isEqualTo("contato@acme.com");
        assertThat(criada.ativa()).isTrue();
    }

    @Test
    void deveRejeitarCnpjInvalidoOuDuplicado() {
        EmpresaRequestDTO invalido = new EmpresaRequestDTO(
                "Acme", "Acme", "11.111.111/1111-11", "a@b.com", null, "SP", "SP", true);
        assertThatThrownBy(() -> empresaService.criar(invalido))
                .isInstanceOf(RequisicaoInvalidaException.class);

        EmpresaRequestDTO duplicado = new EmpresaRequestDTO(
                "Acme", "Acme", "11222333000181", "a@b.com", null, "SP", "SP", true);
        when(empresaRepository.existsByCnpj("11222333000181")).thenReturn(true);
        assertThatThrownBy(() -> empresaService.criar(duplicado))
                .isInstanceOf(RecursoJaExisteException.class);
    }

    @Test
    void deveExcluirEmpresa() {
        UUID id = UUID.randomUUID();
        EmpresaEntity entity = EmpresaEntity.builder().id(id).cnpj("11222333000181").build();
        when(empresaRepository.findById(id)).thenReturn(Optional.of(entity));

        empresaService.excluir(id);

        verify(empresaRepository).delete(entity);
    }
}
