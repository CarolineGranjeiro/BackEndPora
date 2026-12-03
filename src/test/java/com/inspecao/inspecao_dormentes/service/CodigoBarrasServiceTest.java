package com.inspecao.inspecao_dormentes.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodigoBarrasServiceTest {

    private final CodigoBarrasService service =
            new CodigoBarrasService();

    @Test
    void deveAceitarEAN13Valido() {

        String codigo = "2000000000015";

        assertEquals(
                codigo,
                service.validarCodigoBarras(codigo)
        );
    }

    @Test
    void deveRejeitarDigitoVerificadorIncorreto() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validarCodigoBarras("2000000000016")
        );
    }

    @Test
    void deveRejeitarCodigoCurto() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validarCodigoBarras("123456")
        );
    }

    @Test
    void deveRejeitarCodigoLongo() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validarCodigoBarras("12345678901234")
        );
    }

    @Test
    void deveRejeitarCodigoComLetras() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validarCodigoBarras("ABC1234567890")
        );
    }

    @Test
    void deveRejeitarCodigoNulo() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validarCodigoBarras(null)
        );
    }

    @Test
    void deveRejeitarCodigoVazio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.validarCodigoBarras("")
        );
    }

    @Test
    void devePreservarZerosAEsquerda() {

        String codigo = "0123456789012";

        assertEquals(
                codigo,
                service.validarCodigoBarras(codigo)
        );
    }

    @Test
    void deveGerarImagemPNG() {

        byte[] imagem = service.gerarImagem("2000000000015");

        assertNotNull(imagem);
        assertTrue(imagem.length >= 8);

        byte[] assinaturaPNG = {
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };

        for (int i = 0; i < assinaturaPNG.length; i++) {
            assertEquals(assinaturaPNG[i], imagem[i]);
        }
    }
}
