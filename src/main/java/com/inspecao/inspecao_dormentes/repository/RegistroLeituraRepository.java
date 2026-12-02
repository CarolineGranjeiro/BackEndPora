
package com.inspecao.inspecao_dormentes.repository;

import com.inspecao.inspecao_dormentes.model.RegistroLeitura;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroLeituraRepository
        extends JpaRepository<RegistroLeitura, Integer> {

    List<RegistroLeitura>
    findByImportacao_IdOrderByOrdemAsc(
            Integer importacaoId);

    long countByImportacao_Id(
            Integer importacaoId);

    long countByImportacao_IdAndDormenteIsNull(
            Integer importacaoId);

    long countByImportacao_IdAndDormenteIsNotNull(
            Integer importacaoId);
}
