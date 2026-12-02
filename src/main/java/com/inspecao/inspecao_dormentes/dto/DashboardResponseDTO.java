package com.inspecao.inspecao_dormentes.dto;

import java.util.List;

public record DashboardResponseDTO(

        long totalDormentes,
        long identificacoesAvaliadas,
        Long condicaoRequerAtencao,
        Long divergenciasContagem,

        List<IndicadorDTO> condicaoIdentificacoes,
        List<IndicadorDTO> estoquePorEspecie,
        List<IndicadorDTO> estoquePorClasse,

        boolean movimentacoesDisponiveis,
        boolean saldoFisicoDisponivel

) {

    public record IndicadorDTO(
            String nome,
            long quantidade
    ) {
    }
}