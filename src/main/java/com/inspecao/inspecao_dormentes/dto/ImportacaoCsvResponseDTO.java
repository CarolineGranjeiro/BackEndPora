package com.inspecao.inspecao_dormentes.dto;

import java.time.LocalDateTime;

public record ImportacaoCsvResponseDTO(
        Integer id,
        String nomeArquivo,
        LocalDateTime dataImportacao,
        String origem,
        Integer totalRegistros,
        long dormentesIdentificados,
        long dormentesNaoIdentificados,
        boolean importacaoDuplicada,
        String mensagem
) {
}