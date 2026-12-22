package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.empresa.EmpresaRequestDTO;
import io.github.empty7k.alocahub.dto.empresa.EmpresaResponseDTO;
import io.github.empty7k.alocahub.service.EmpresaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmpresaController.class)
@Import(SecurityConfig.class)
class EmpresaControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private EmpresaService empresaService;

    @Test
    void deveExecutarCrudCompletoDeEmpresa() throws Exception {
        UUID id = UUID.randomUUID();
        EmpresaRequestDTO req = new EmpresaRequestDTO(
                "Acme Ltda", "Acme", "11222333000181", "contato@acme.com", null, "São Paulo", "SP", true);
        EmpresaResponseDTO res = new EmpresaResponseDTO(
                id, "Acme Ltda", "Acme", "11222333000181", "contato@acme.com", null, "São Paulo", "SP", true);

        when(empresaService.criar(req)).thenReturn(res);
        when(empresaService.buscarPorId(id)).thenReturn(res);
        when(empresaService.listar(eq(null), any())).thenReturn(new PageImpl<>(List.of(res), PageRequest.of(0, 10), 1));
        when(empresaService.atualizar(id, req)).thenReturn(res);
        doNothing().when(empresaService).excluir(id);

        var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));

        mockMvc.perform(post("/empresas").with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/empresas/" + id)));

        mockMvc.perform(get("/empresas/{id}", id).with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cnpj").value("11222333000181"));

        mockMvc.perform(get("/empresas").with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nomeFantasia").value("Acme"));

        mockMvc.perform(put("/empresas/{id}", id).with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/empresas/{id}", id).with(admin))
                .andExpect(status().isNoContent());
    }
}
