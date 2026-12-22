package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.dashboard.DashboardResumoResponseDTO;
import io.github.empty7k.alocahub.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Indicadores e KPIs operacionais do AlocaHub")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/resumo")
    @Operation(summary = "Obter resumo de indicadores (ocupação, bench, vagas e alocações vencendo)")
    public ResponseEntity<DashboardResumoResponseDTO> resumo(
            @RequestParam(name = "diasAviso", defaultValue = "30") @Min(1) @Max(365) int diasAviso) {
        return ResponseEntity.ok(dashboardService.obterResumo(diasAviso));
    }
}
