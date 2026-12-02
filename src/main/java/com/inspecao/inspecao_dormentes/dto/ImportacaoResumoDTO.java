package com.inspecao.inspecao_dormentes.dto;

import java.time.LocalDateTime;

public record ImportacaoResumoDTO(
        Integer id,
        String nomeArquivo,
        LocalDateTime dataImportacao,
        String origem,
        Integer totalRegistros
) {
}