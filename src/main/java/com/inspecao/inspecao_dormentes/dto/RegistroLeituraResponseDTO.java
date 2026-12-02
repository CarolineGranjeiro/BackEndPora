package com.inspecao.inspecao_dormentes.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record RegistroLeituraResponseDTO(
        Integer ordem,
        String codigoBarras,
        Integer dormenteId,
        String numeroSerie,
        LocalDateTime dataImportacao,
        Map<String, String> dadosAdicionais
) {
}
