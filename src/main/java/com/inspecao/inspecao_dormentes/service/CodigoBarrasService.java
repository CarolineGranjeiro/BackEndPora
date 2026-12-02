
package com.inspecao.inspecao_dormentes.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class CodigoBarrasService {

    public String validarCodigoBarras(String codigo) {

        if (codigo == null || !codigo.matches("[0-9]{13}")) {
            throw new IllegalArgumentException(
                    "O código EAN-13 deve conter exatamente 13 dígitos."
            );
        }

        int soma = 0;

        for (int i = 0; i < 12; i++) {

            int digito = codigo.charAt(i) - '0';

            soma += digito * (i % 2 == 0 ? 1 : 3);
        }

        int digitoEsperado = (10 - (soma % 10)) % 10;

        int digitoInformado = codigo.charAt(12) - '0';

        if (digitoEsperado != digitoInformado) {
            throw new IllegalArgumentException(
                    "Código EAN-13 inválido: dígito verificador incorreto."
            );
        }

        return codigo;
    }

    public byte[] gerarImagem(String conteudo) {

        String codigo = validarCodigoBarras(conteudo);

        try {
            BitMatrix matriz = new MultiFormatWriter().encode(
                    codigo,
                    BarcodeFormat.EAN_13,
                    600,
                    150
            );

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            MatrixToImageWriter.writeToStream(
                    matriz,
                    "PNG",
                    output
            );

            return output.toByteArray();

        } catch (WriterException | IOException e) {
            throw new IllegalStateException(
                    "Erro ao gerar imagem do código EAN-13.", e
            );
        }
    }
}
