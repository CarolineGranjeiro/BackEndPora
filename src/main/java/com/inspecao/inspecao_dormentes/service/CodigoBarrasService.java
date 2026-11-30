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

    public byte[] gerarImagem(String conteudo) {

        if (conteudo == null || conteudo.isBlank()) {
            throw new IllegalArgumentException(
                    "Informe um código de barras válido."
            );
        }

        if (!conteudo.matches("[0-9]{1,80}")) {
            throw new IllegalArgumentException(
                    "O código de barras deve conter de 1 a 80 números."
            );
        }

        try {
            BitMatrix matriz = new MultiFormatWriter().encode(
                    conteudo,
                    BarcodeFormat.CODE_128,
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
                    "Erro ao gerar imagem do código de barras.", e
            );
        }
    }
}