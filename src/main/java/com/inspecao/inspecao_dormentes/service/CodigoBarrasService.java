
package com.inspecao.inspecao_dormentes.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;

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

            BufferedImage imagemCodigo =
                    MatrixToImageWriter.toBufferedImage(matriz);

            int largura = imagemCodigo.getWidth();
            int alturaCodigo = imagemCodigo.getHeight();
            int alturaTexto = 40;

            BufferedImage imagemFinal = new BufferedImage(
                    largura,
                    alturaCodigo + alturaTexto,
                    BufferedImage.TYPE_INT_RGB
            );

            Graphics2D g2d = imagemFinal.createGraphics();

            try {
                // Fundo branco
                g2d.setColor(Color.WHITE);
                g2d.fillRect(
                        0, 0, largura, alturaCodigo + alturaTexto
                );

                // Desenha o código de barras
                g2d.drawImage(imagemCodigo, 0, 0, null);

                // Configuração da numeração
                g2d.setColor(Color.BLACK);
                g2d.setFont(new Font("Monospaced", Font.PLAIN, 24));

                g2d.setRenderingHint(
                        RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON
                );

                // Formatação visual do EAN-13
                String texto = codigo.substring(0, 1) + " "
                        + codigo.substring(1, 7) + " "
                        + codigo.substring(7);

                // Centraliza o texto
                FontMetrics metrics = g2d.getFontMetrics();

                int x = (largura - metrics.stringWidth(texto)) / 2;
                int y = alturaCodigo + 28;

                g2d.drawString(texto, x, y);

            } finally {
                g2d.dispose();
            }

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            ImageIO.write(imagemFinal, "PNG", output);

            return output.toByteArray();

        } catch (WriterException | IOException e) {
            throw new IllegalStateException(
                    "Erro ao gerar imagem do código EAN-13.", e
            );
        }
    }
}