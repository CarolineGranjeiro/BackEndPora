package com.inspecao.inspecao_dormentes.controller;

import com.inspecao.inspecao_dormentes.dto.DashboardResponseDTO;
import com.inspecao.inspecao_dormentes.service.DashboardService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(
            DashboardService dashboardService
    ) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/resumo")
    public ResponseEntity<DashboardResponseDTO> buscarResumo() {

        return ResponseEntity.ok(
                dashboardService.buscarResumo()
        );
    }
}