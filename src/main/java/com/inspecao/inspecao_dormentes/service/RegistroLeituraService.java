package com.inspecao.inspecao_dormentes.service;

import com.inspecao.inspecao_dormentes.dto.ImportacaoResumoDTO;
import com.inspecao.inspecao_dormentes.dto.RegistroLeituraResponseDTO;
import com.inspecao.inspecao_dormentes.model.Dormente;
import com.inspecao.inspecao_dormentes.model.ImportacaoCsv;
import com.inspecao.inspecao_dormentes.model.RegistroLeitura;
import com.inspecao.inspecao_dormentes.repository.ImportacaoCsvRepository;
import com.inspecao.inspecao_dormentes.repository.RegistroLeituraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RegistroLeituraService {

    private static final String ORIGEM_COREMOTION = "COREMOTION";

    private final ImportacaoCsvRepository importacaoCsvRepository;
    private final RegistroLeituraRepository registroLeituraRepository;

    public RegistroLeituraService(
            ImportacaoCsvRepository importacaoCsvRepository,
            RegistroLeituraRepository registroLeituraRepository) {
        this.importacaoCsvRepository = importacaoCsvRepository;
        this.registroLeituraRepository = registroLeituraRepository;
    }

    @Transactional(readOnly = true)
    public List<RegistroLeituraResponseDTO> listarLeiturasUltimaImportacao() {
        return importacaoCsvRepository
                .findFirstByOrigemOrderByDataImportacaoDescIdDesc(ORIGEM_COREMOTION)
                .map(importacao -> registroLeituraRepository
                        .findByImportacao_IdOrderByOrdemAsc(importacao.getId())
                        .stream()
                        .map(registro -> toLeituraDTO(registro, importacao))
                        .toList())
                .orElse(List.of());
    }

    @Transactional(readOnly = true)
    public List<ImportacaoResumoDTO> listarHistoricoImportacoes() {
        return importacaoCsvRepository
                .findByOrigemOrderByDataImportacaoDescIdDesc(ORIGEM_COREMOTION)
                .stream()
                .map(this::toImportacaoDTO)
                .toList();
    }

    private RegistroLeituraResponseDTO toLeituraDTO(RegistroLeitura registro, ImportacaoCsv importacao) {
        Dormente dormente = registro.getDormente();
        return new RegistroLeituraResponseDTO(
                registro.getOrdem(),
                registro.getCodigoBarras(),
                dormente != null ? dormente.getId() : null,
                dormente != null ? dormente.getNumeroSerie() : null,
                importacao.getDataImportacao(),
                registro.getDadosAdicionais()
        );
    }

    private ImportacaoResumoDTO toImportacaoDTO(ImportacaoCsv importacao) {
        return new ImportacaoResumoDTO(
                importacao.getId(),
                importacao.getNomeArquivo(),
                importacao.getDataImportacao(),
                importacao.getOrigem(),
                importacao.getTotalRegistros()
        );
    }
}