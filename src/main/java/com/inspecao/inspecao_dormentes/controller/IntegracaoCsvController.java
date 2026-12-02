package com.inspecao.inspecao_dormentes.controller;

import com.inspecao.inspecao_dormentes.dto.ImportacaoCsvResponseDTO;
import com.inspecao.inspecao_dormentes.model.Usuario;
import com.inspecao.inspecao_dormentes.service.IntegracaoCsvService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/integracao/coremotion")
public class IntegracaoCsvController {

    private final IntegracaoCsvService integracaoCsvService;

    public IntegracaoCsvController(
            IntegracaoCsvService integracaoCsvService
    ) {
        this.integracaoCsvService = integracaoCsvService;
    }

    @PostMapping(
            value = "/importar",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImportacaoCsvResponseDTO> importar(
            @RequestParam("arquivo") MultipartFile arquivo,
            @AuthenticationPrincipal Usuario usuario
    ) {

        if (usuario == null || usuario.getId() == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        ImportacaoCsvResponseDTO resposta =
                integracaoCsvService.importar(arquivo, usuario);

        if (resposta.importacaoDuplicada()) {
            return ResponseEntity.ok(resposta);
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resposta);
    }
}