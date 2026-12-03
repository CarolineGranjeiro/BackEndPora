package com.inspecao.inspecao_dormentes.service;

import com.inspecao.inspecao_dormentes.dto.DashboardResponseDTO;
import com.inspecao.inspecao_dormentes.dto.DashboardResponseDTO.IndicadorDTO;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final JdbcTemplate jdbcTemplate;

    public DashboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public DashboardResponseDTO buscarResumo() {

        long totalDormentes = contar("""
                SELECT COUNT(*)
                FROM dormentes
                """);

        long identificacoesAvaliadas = contar("""
                SELECT COUNT(DISTINCT dormente_id)
                FROM inspecoes
                """);

        List<IndicadorDTO> condicaoIdentificacoes =
                consultarIndicadores("""
                        SELECT ultima.status AS nome,
                               COUNT(*) AS quantidade
                        FROM (
                            SELECT status,
                                   ROW_NUMBER() OVER (
                                       PARTITION BY dormente_id
                                       ORDER BY data_inspecao DESC, id DESC
                                   ) AS posicao
                            FROM inspecoes
                        ) ultima
                        WHERE ultima.posicao = 1
                        GROUP BY ultima.status
                        ORDER BY quantidade DESC, nome
                        """);

        List<IndicadorDTO> estoquePorEspecie =
                consultarIndicadores("""
                        SELECT COALESCE(
                            NULLIF(TRIM(especie), ''),
                            'Não informada'
                        ) AS nome,
                        COUNT(*) AS quantidade
                        FROM dormentes
                        WHERE UPPER(TRIM(material)) = 'MADEIRA'
                        GROUP BY nome
                        ORDER BY quantidade DESC, nome
                        """);

        List<IndicadorDTO> estoquePorClasse =
                consultarIndicadores("""
                        SELECT COALESCE(
                            NULLIF(TRIM(classe_madeira), ''),
                            'Não informada'
                        ) AS nome,
                        COUNT(*) AS quantidade
                        FROM dormentes
                        GROUP BY nome
                        ORDER BY quantidade DESC, nome
                        """);

        return new DashboardResponseDTO(
                totalDormentes,
                identificacoesAvaliadas,
                null,
                null,
                condicaoIdentificacoes,
                estoquePorEspecie,
                estoquePorClasse,
                false,
                false
        );
    }

    private long contar(String sql) {

        Long resultado = jdbcTemplate.queryForObject(
                sql, Long.class
        );

        return resultado != null ? resultado : 0L;
    }

    private List<IndicadorDTO> consultarIndicadores(String sql) {

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new IndicadorDTO(
                        rs.getString("nome"),
                        rs.getLong("quantidade")
                )
        );
    }
}