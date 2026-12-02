
package com.inspecao.inspecao_dormentes.repository;

import com.inspecao.inspecao_dormentes.model.ImportacaoCsv;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImportacaoCsvRepository
        extends JpaRepository<ImportacaoCsv, Integer> {

    boolean existsByHashArquivo(String hashArquivo);

    Optional<ImportacaoCsv> findByHashArquivo(
            String hashArquivo);

    Optional<ImportacaoCsv>
    findFirstByOrigemOrderByDataImportacaoDescIdDesc(
            String origem);

    List<ImportacaoCsv>
    findByOrigemOrderByDataImportacaoDescIdDesc(
            String origem);
}
