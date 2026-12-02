package org.bcc.bloom.util;

import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;

/** Redimensiona e codifica imagens de produtos em JPEG para reduzir o tamanho armazenado. */
public final class CompressorImagem {
    private static final int LADO_MAXIMO = 600;
    private static final float QUALIDADE_JPEG = 0.82f;

    private CompressorImagem() {}

    public static byte[] comprimirProduto(File arquivo) throws IOException {
        BufferedImage original = ImageIO.read(arquivo);
        if (original == null) {
            throw new IOException("O arquivo selecionado não contém uma imagem válida.");
        }

        double escala = Math.min(1.0, (double) LADO_MAXIMO
                / Math.max(original.getWidth(), original.getHeight()));
        int largura = Math.max(1, (int) Math.round(original.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(original.getHeight() * escala));

        BufferedImage redimensionada = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D grafico = redimensionada.createGraphics();
        try {
            // JPEG não suporta transparência; áreas transparentes ficam brancas.
            grafico.setColor(Color.WHITE);
            grafico.fillRect(0, 0, largura, altura);
            grafico.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            grafico.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            grafico.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            grafico.drawImage(original, 0, 0, largura, altura, null);
        } finally {
            grafico.dispose();
        }

        Iterator<ImageWriter> escritores = ImageIO.getImageWritersByFormatName("jpeg");
        if (!escritores.hasNext()) {
            throw new IOException("Não há codificador JPEG disponível.");
        }

        ImageWriter escritor = escritores.next();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             ImageOutputStream saida = ImageIO.createImageOutputStream(bytes)) {
            escritor.setOutput(saida);
            ImageWriteParam parametros = escritor.getDefaultWriteParam();
            parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parametros.setCompressionQuality(QUALIDADE_JPEG);
            escritor.write(null, new javax.imageio.IIOImage(redimensionada, null, null), parametros);
            saida.flush();
            return bytes.toByteArray();
        } finally {
            escritor.dispose();
        }
    }
}
