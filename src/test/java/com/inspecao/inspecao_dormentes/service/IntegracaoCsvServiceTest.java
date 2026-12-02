package com.inspecao.inspecao_dormentes.service;

import com.inspecao.inspecao_dormentes.dto.ImportacaoCsvResponseDTO;
import com.inspecao.inspecao_dormentes.model.Dormente;
import com.inspecao.inspecao_dormentes.model.ImportacaoCsv;
import com.inspecao.inspecao_dormentes.model.RegistroLeitura;
import com.inspecao.inspecao_dormentes.model.Usuario;
import com.inspecao.inspecao_dormentes.repository.DormenteRepository;
import com.inspecao.inspecao_dormentes.repository.ImportacaoCsvRepository;
import com.inspecao.inspecao_dormentes.repository.RegistroLeituraRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IntegracaoCsvServiceTest {

    private ImportacaoCsvRepository importacaoRepository;
    private RegistroLeituraRepository registroRepository;
    private DormenteRepository dormenteRepository;

    private IntegracaoCsvService service;
    private Usuario usuario;

    private static final String CODIGO_VALIDO = "2000000000015";
    private static final String CODIGO_ZERO = "0123456789012";
    private static final String CODIGO_INVALIDO = "2000000000016";

    @BeforeEach
    void configurar() {

        importacaoRepository = mock(ImportacaoCsvRepository.class);
        registroRepository = mock(RegistroLeituraRepository.class);
        dormenteRepository = mock(DormenteRepository.class);

        usuario = mock(Usuario.class);

        CodigoBarrasService codigoBarrasService =
                new CodigoBarrasService();

        service = new IntegracaoCsvService(
                importacaoRepository,
                registroRepository,
                dormenteRepository,
                codigoBarrasService
        );

        when(importacaoRepository.findByHashArquivo(anyString()))
                .thenReturn(Optional.empty());

        when(dormenteRepository.findByCodigoBarras(anyString()))
                .thenReturn(Optional.empty());

        when(importacaoRepository.save(any(ImportacaoCsv.class)))
                .thenAnswer(invocacao -> {

                    ImportacaoCsv importacao =
                            invocacao.getArgument(0);

                    ImportacaoCsv resultado = spy(importacao);

                    doReturn(1).when(resultado).getId();

                    doReturn(LocalDateTime.now())
                            .when(resultado).getDataImportacao();

                    return resultado;
                });
    }

    private MockMultipartFile criarArquivo(String conteudo) {

        return new MockMultipartFile(
                "arquivo",
                "leituras.csv",
                "text/csv",
                conteudo.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void verificarQueNaoSalvou() {

        verify(importacaoRepository, never())
                .save(any(ImportacaoCsv.class));

        verify(registroRepository, never())
                .saveAll(any());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private List<RegistroLeitura> capturarLeituras() {

        ArgumentCaptor<Iterable<RegistroLeitura>> captor =
                ArgumentCaptor.forClass((Class) Iterable.class);

        verify(registroRepository).saveAll(captor.capture());

        return (List<RegistroLeitura>) captor.getValue();
    }

    // TESTE 1

    @Test
    @DisplayName("Deve importar um CSV válido")
    void deveImportarCsvValido() {

        Dormente dormente = mock(Dormente.class);

        when(dormenteRepository.findByCodigoBarras(CODIGO_VALIDO))
                .thenReturn(Optional.of(dormente));

        when(registroRepository
                .countByImportacao_IdAndDormenteIsNotNull(1))
                .thenReturn(1L);

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_VALIDO
        );

        ImportacaoCsvResponseDTO resposta =
                service.importar(arquivo, usuario);

        assertEquals(1, resposta.id());
        assertEquals("leituras.csv", resposta.nomeArquivo());
        assertEquals("COREMOTION", resposta.origem());
        assertEquals(1, resposta.totalRegistros());
        assertEquals(1L, resposta.dormentesIdentificados());
        assertFalse(resposta.importacaoDuplicada());

        List<RegistroLeitura> leituras = capturarLeituras();

        assertEquals(1, leituras.size());
        assertEquals(dormente, leituras.get(0).getDormente());
    }

    // TESTE 2

    @Test
    @DisplayName("Deve rejeitar arquivo vazio")
    void deveRejeitarArquivoVazio() {

        MockMultipartFile arquivo = criarArquivo("");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importar(arquivo, usuario)
        );

        verificarQueNaoSalvou();
    }

    // TESTE 3

    @Test
    @DisplayName("Deve rejeitar extensão diferente de CSV")
    void deveRejeitarExtensaoInvalida() {

        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo",
                "leituras.txt",
                "text/plain",
                "teste".getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importar(arquivo, usuario)
        );

        verificarQueNaoSalvou();
    }

    // TESTE 4

    @Test
    @DisplayName("Deve rejeitar código EAN-13 inválido")
    void deveRejeitarCodigoInvalido() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_VALIDO + "\n"
                        + "2," + CODIGO_INVALIDO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importar(arquivo, usuario)
        );

        verificarQueNaoSalvou();
    }

    // TESTE 5

    @Test
    @DisplayName("Deve preservar zero à esquerda do EAN-13")
    void devePreservarZeroAEsquerda() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_ZERO
        );

        service.importar(arquivo, usuario);

        List<RegistroLeitura> leituras = capturarLeituras();

        assertEquals(
                CODIGO_ZERO,
                leituras.get(0).getCodigoBarras()
        );

        assertEquals(
                13,
                leituras.get(0).getCodigoBarras().length()
        );

        verify(dormenteRepository)
                .findByCodigoBarras(CODIGO_ZERO);
    }

    // TESTE 6

    @Test
    @DisplayName("Não deve salvar novamente arquivo duplicado")
    void deveIdentificarArquivoDuplicado() {

        ImportacaoCsv existente = mock(ImportacaoCsv.class);

        when(existente.getId()).thenReturn(10);
        when(existente.getNomeArquivo()).thenReturn("leituras.csv");
        when(existente.getOrigem()).thenReturn("COREMOTION");
        when(existente.getTotalRegistros()).thenReturn(1);

        when(importacaoRepository.findByHashArquivo(anyString()))
                .thenReturn(Optional.of(existente));

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_VALIDO
        );

        ImportacaoCsvResponseDTO resposta =
                service.importar(arquivo, usuario);

        assertTrue(resposta.importacaoDuplicada());
        assertEquals(10, resposta.id());

        verificarQueNaoSalvou();

        verifyNoInteractions(dormenteRepository);
    }

    // TESTE 7

    @Test
    @DisplayName("Deve armazenar leitura de dormente não cadastrado")
    void deveAceitarDormenteNaoCadastrado() {

        when(registroRepository
                .countByImportacao_IdAndDormenteIsNull(1))
                .thenReturn(1L);

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_VALIDO
        );

        ImportacaoCsvResponseDTO resposta =
                service.importar(arquivo, usuario);

        List<RegistroLeitura> leituras = capturarLeituras();

        assertNull(leituras.get(0).getDormente());

        assertEquals(
                CODIGO_VALIDO,
                leituras.get(0).getCodigoBarras()
        );

        assertEquals(1L, resposta.dormentesNaoIdentificados());
    }

    // TESTE 8

    @Test
    @DisplayName("Deve rejeitar ordens duplicadas")
    void deveRejeitarOrdensDuplicadas() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_VALIDO + "\n"
                        + "1," + CODIGO_ZERO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importar(arquivo, usuario)
        );

        verificarQueNaoSalvou();
    }

    // TESTE 9

    @Test
    @DisplayName("Deve rejeitar cabeçalho inválido")
    void deveRejeitarCabecalhoInvalido() {

        MockMultipartFile arquivo = criarArquivo(
                "numero,codigo\n"
                        + "1," + CODIGO_VALIDO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importar(arquivo, usuario)
        );

        verificarQueNaoSalvou();
    }

    // TESTE 10

    @Test
    @DisplayName("Deve aceitar separador ponto e vírgula")
    void deveAceitarPontoEVirgula() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem;codigo_barras\n"
                        + "1;" + CODIGO_VALIDO
        );

        ImportacaoCsvResponseDTO resposta =
                service.importar(arquivo, usuario);

        assertEquals(1, resposta.totalRegistros());

        List<RegistroLeitura> leituras = capturarLeituras();

        assertEquals(
                CODIGO_VALIDO,
                leituras.get(0).getCodigoBarras()
        );
    }

    // TESTE 11

    @Test
    @DisplayName("Deve preservar colunas adicionais")
    void devePreservarColunasAdicionais() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras,local,observacao\n"
                        + "1," + CODIGO_VALIDO
                        + ",Patio A,\"Leitura, confirmada\""
        );

        service.importar(arquivo, usuario);

        List<RegistroLeitura> leituras = capturarLeituras();

        RegistroLeitura leitura = leituras.get(0);

        assertEquals(
                "Patio A",
                leitura.getDadosAdicionais().get("local")
        );

        assertEquals(
                "Leitura, confirmada",
                leitura.getDadosAdicionais().get("observacao")
        );
    }

    // TESTE 12

    @Test
    @DisplayName("Deve aceitar CSV contendo somente cabeçalho")
    void deveAceitarSomenteCabecalho() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
        );

        ImportacaoCsvResponseDTO resposta =
                service.importar(arquivo, usuario);

        assertEquals(0, resposta.totalRegistros());
        assertEquals(0L, resposta.dormentesIdentificados());
        assertEquals(0L, resposta.dormentesNaoIdentificados());

        assertTrue(capturarLeituras().isEmpty());
    }

    // TESTE 13

    @Test
    @DisplayName("Deve rejeitar ordem negativa ou igual a zero")
    void deveRejeitarOrdemInvalida() {

        for (int ordem : new int[]{0, -1}) {

            MockMultipartFile arquivo = criarArquivo(
                    "ordem,codigo_barras\n"
                            + ordem + "," + CODIGO_VALIDO
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> service.importar(arquivo, usuario)
            );
        }

        verificarQueNaoSalvou();
    }

    // TESTE 14

    @Test
    @DisplayName("Deve aceitar código repetido em ordens diferentes")
    void deveAceitarCodigoRepetido() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1," + CODIGO_VALIDO + "\n"
                        + "2," + CODIGO_VALIDO
        );

        ImportacaoCsvResponseDTO resposta =
                service.importar(arquivo, usuario);

        assertEquals(2, resposta.totalRegistros());

        List<RegistroLeitura> leituras = capturarLeituras();

        assertEquals(2, leituras.size());
        assertEquals(1, leituras.get(0).getOrdem());
        assertEquals(2, leituras.get(1).getOrdem());

        // Confirma que o cache evitou consultas repetidas.
        verify(dormenteRepository, times(1))
                .findByCodigoBarras(CODIGO_VALIDO);
    }

    // TESTE 15

    @Test
    @DisplayName("Deve rejeitar quantidade incorreta de colunas")
    void deveRejeitarQuantidadeIncorretaDeColunas() {

        MockMultipartFile arquivo = criarArquivo(
                "ordem,codigo_barras\n"
                        + "1"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importar(arquivo, usuario)
        );

        verificarQueNaoSalvou();
    }
}