package com.inspecao.inspecao_dormentes.controller;

import com.inspecao.inspecao_dormentes.dto.ImportacaoResumoDTO;
import com.inspecao.inspecao_dormentes.dto.RegistroLeituraResponseDTO;
import com.inspecao.inspecao_dormentes.service.RegistroLeituraService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/integracao/coremotion")
public class RegistroLeituraController {

    private final RegistroLeituraService service;

    public RegistroLeituraController(RegistroLeituraService service) {
        this.service = service;
    }

    @GetMapping("/leituras")
    public ResponseEntity<List<RegistroLeituraResponseDTO>> listarLeiturasUltimaImportacao() {
        return ResponseEntity.ok(service.listarLeiturasUltimaImportacao());
    }

    @GetMapping("/importacoes")
    public ResponseEntity<List<ImportacaoResumoDTO>> listarHistoricoImportacoes() {
        return ResponseEntity.ok(service.listarHistoricoImportacoes());
    }
}