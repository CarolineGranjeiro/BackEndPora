
package com.inspecao.inspecao_dormentes.controller;

import com.inspecao.inspecao_dormentes.dto.DormenteRequestDTO;
import com.inspecao.inspecao_dormentes.dto.DormenteResponseDTO;
import com.inspecao.inspecao_dormentes.service.DormenteService;
import com.inspecao.inspecao_dormentes.service.CodigoBarrasService;
import com.inspecao.inspecao_dormentes.exception.ResourceNotFoundException;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dormentes")
public class DormenteController {

    private final DormenteService dormenteService;
    private final CodigoBarrasService codigoBarrasService;

    public DormenteController(
            DormenteService dormenteService,
            CodigoBarrasService codigoBarrasService) {

        this.dormenteService = dormenteService;
        this.codigoBarrasService = codigoBarrasService;
    }

    @PostMapping
    public ResponseEntity<DormenteResponseDTO> criar(
            @RequestBody @Valid DormenteRequestDTO dto) {

        DormenteResponseDTO resposta = dormenteService.criar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resposta);
    }

    @GetMapping
    public ResponseEntity<List<DormenteResponseDTO>> listar() {

        return ResponseEntity.ok(
                dormenteService.listarTodos()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<DormenteResponseDTO> buscarPorId(
            @PathVariable("id") Integer id) {

        return ResponseEntity.ok(
                dormenteService.buscarPorId(id)
        );
    }

    @GetMapping("/codigo-barras/{codigoBarras}")
    public ResponseEntity<DormenteResponseDTO> buscarPorCodigoBarras(
            @PathVariable("codigoBarras") String codigoBarras) {

        return ResponseEntity.ok(
                dormenteService.buscarPorCodigoBarras(codigoBarras)
        );
    }

    @GetMapping(
            value = "/{id}/codigo-barras/imagem",
            produces = MediaType.IMAGE_PNG_VALUE
    )
    public ResponseEntity<byte[]> gerarImagemCodigoBarras(
            @PathVariable("id") Integer id) {

        DormenteResponseDTO dormente = dormenteService.buscarPorId(id);

        if (dormente.codigoBarras() == null ||
                dormente.codigoBarras().isBlank()) {

            throw new ResourceNotFoundException(
                    "Este dormente não possui um código de barras."
            );
        }

        byte[] imagem = codigoBarrasService.gerarImagem(
                dormente.codigoBarras()
        );

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(imagem);
    }
}
