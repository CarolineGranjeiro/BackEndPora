package com.inspecao.inspecao_dormentes.service;

import com.inspecao.inspecao_dormentes.dto.ImportacaoResumoDTO;
import com.inspecao.inspecao_dormentes.dto.RegistroLeituraResponseDTO;
import com.inspecao.inspecao_dormentes.model.Dormente;
import com.inspecao.inspecao_dormentes.model.ImportacaoCsv;
import com.inspecao.inspecao_dormentes.model.RegistroLeitura;
import com.inspecao.inspecao_dormentes.repository.ImportacaoCsvRepository;
import com.inspecao.inspecao_dormentes.repository.RegistroLeituraRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistroLeituraServiceTest {

    @Mock
    private ImportacaoCsvRepository importacaoCsvRepository;

    @Mock
    private RegistroLeituraRepository registroLeituraRepository;

    @InjectMocks
    private RegistroLeituraService service;

    @Test
    void deveRetornarListaVaziaQuandoNaoHouverImportacao() {
        when(importacaoCsvRepository.findFirstByOrigemOrderByDataImportacaoDescIdDesc("COREMOTION"))
                .thenReturn(Optional.empty());

        List<RegistroLeituraResponseDTO> resultado = service.listarLeiturasUltimaImportacao();

        assertTrue(resultado.isEmpty());
    }

    @Test
    void deveRetornarLeiturasDaUltimaImportacaoComDormenteENullQuandoNaoVinculado() {
        LocalDateTime agora = LocalDateTime.of(2026, 12, 2, 12, 0);
        ImportacaoCsv importacao = new ImportacaoCsv("leituras.csv", "hash123", "COREMOTION", 2, null);
        ReflectionTestUtils.setField(importacao, "id", 1);
        ReflectionTestUtils.setField(importacao, "dataImportacao", agora);

        Dormente dormente = new Dormente();
        dormente.setId(10);
        dormente.setNumeroSerie("DRM-0010");

        RegistroLeitura r1 = new RegistroLeitura(importacao, dormente, 1, "7891234567895", Map.of("setor", "A1"));
        RegistroLeitura r2 = new RegistroLeitura(importacao, null, 2, "7890000000001", null);

        when(importacaoCsvRepository.findFirstByOrigemOrderByDataImportacaoDescIdDesc("COREMOTION"))
                .thenReturn(Optional.of(importacao));
        when(registroLeituraRepository.findByImportacao_IdOrderByOrdemAsc(1))
                .thenReturn(List.of(r1, r2));

        List<RegistroLeituraResponseDTO> resultado = service.listarLeiturasUltimaImportacao();

        assertEquals(2, resultado.size());

        assertEquals(1, resultado.get(0).ordem());
        assertEquals("7891234567895", resultado.get(0).codigoBarras());
        assertEquals(10, resultado.get(0).dormenteId());
        assertEquals("DRM-0010", resultado.get(0).numeroSerie());
        assertEquals(agora, resultado.get(0).dataImportacao());
        assertEquals(Map.of("setor", "A1"), resultado.get(0).dadosAdicionais());

        assertEquals(2, resultado.get(1).ordem());
        assertNull(resultado.get(1).dormenteId());
        assertNull(resultado.get(1).numeroSerie());
        assertNull(resultado.get(1).dadosAdicionais());
    }

    @Test
    void deveListarHistoricoDeImportacoes() {
        LocalDateTime agora = LocalDateTime.of(2026, 12, 2, 12, 0);
        ImportacaoCsv imp = new ImportacaoCsv("esp_01.csv", "hash999", "COREMOTION", 5, null);
        ReflectionTestUtils.setField(imp, "id", 3);
        ReflectionTestUtils.setField(imp, "dataImportacao", agora);

        when(importacaoCsvRepository.findByOrigemOrderByDataImportacaoDescIdDesc("COREMOTION"))
                .thenReturn(List.of(imp));

        List<ImportacaoResumoDTO> historico = service.listarHistoricoImportacoes();

        assertEquals(1, historico.size());
        assertEquals(3, historico.get(0).id());
        assertEquals("esp_01.csv", historico.get(0).nomeArquivo());
        assertEquals(agora, historico.get(0).dataImportacao());
        assertEquals("COREMOTION", historico.get(0).origem());
        assertEquals(5, historico.get(0).totalRegistros());
    }
}