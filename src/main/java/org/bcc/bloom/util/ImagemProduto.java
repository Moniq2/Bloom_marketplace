package org.bcc.bloom.util;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.image.Image;
import java.io.ByteArrayInputStream;

public final class ImagemProduto {
    private ImagemProduto() {}

    public static Image fromBytes(byte[] bytes) {
        return bytes == null || bytes.length == 0 ? null : new Image(new ByteArrayInputStream(bytes));
    }

    public static void preencherRecortando(ImageView visualizacao, Image imagem,
                                           double largura, double altura) {
        visualizacao.setImage(imagem);
        visualizacao.setFitWidth(largura);
        visualizacao.setFitHeight(altura);
        visualizacao.setPreserveRatio(false);
        visualizacao.setSmooth(true);

        if (imagem == null || imagem.getWidth() <= 0 || imagem.getHeight() <= 0
                || largura <= 0 || altura <= 0) {
            visualizacao.setImage(imagem);
            visualizacao.setViewport(null);
            visualizacao.setPreserveRatio(true);
            return;
        }

        PixelReader leitor = imagem.getPixelReader();
        if (leitor == null) {
            visualizacao.setImage(imagem);
            visualizacao.setViewport(null);
            visualizacao.setPreserveRatio(true);
            return;
        }

        double proporcaoAlvo = largura / altura;
        double proporcaoImagem = imagem.getWidth() / imagem.getHeight();
        double larguraRecorte = imagem.getWidth();
        double alturaRecorte = imagem.getHeight();
        double inicioX = 0;
        double inicioY = 0;

        if (proporcaoImagem > proporcaoAlvo) {
            larguraRecorte = imagem.getHeight() * proporcaoAlvo;
            inicioX = (imagem.getWidth() - larguraRecorte) / 2;
        } else {
            alturaRecorte = imagem.getWidth() / proporcaoAlvo;
            inicioY = (imagem.getHeight() - alturaRecorte) / 2;
        }

        int larguraSaida = Math.max(1, (int) Math.round(largura));
        int alturaSaida = Math.max(1, (int) Math.round(altura));
        WritableImage recortada = new WritableImage(larguraSaida, alturaSaida);
        PixelWriter gravador = recortada.getPixelWriter();

        for (int y = 0; y < alturaSaida; y++) {
            int origemY = Math.min((int) imagem.getHeight() - 1,
                    (int) (inicioY + (y + 0.5) * alturaRecorte / alturaSaida));
            for (int x = 0; x < larguraSaida; x++) {
                int origemX = Math.min((int) imagem.getWidth() - 1,
                        (int) (inicioX + (x + 0.5) * larguraRecorte / larguraSaida));
                gravador.setArgb(x, y, leitor.getArgb(origemX, origemY));
            }
        }

        visualizacao.setImage(recortada);
        visualizacao.setViewport(null);
    }

    public static void arredondarTopo(ImageView visualizacao, double largura,
                                      double altura, double raio) {
        arredondar(visualizacao, largura, altura, raio);
    }

    public static void arredondar(ImageView visualizacao, double largura,
                                  double altura, double raio) {
        Rectangle recorte = new Rectangle(largura, altura);
        recorte.setArcWidth(raio * 2);
        recorte.setArcHeight(raio * 2);
        recorte.setFill(javafx.scene.paint.Color.BLACK);
        visualizacao.setClip(recorte);
    }

    public static void circular(ImageView visualizacao, double largura,
                                double altura) {
        visualizacao.setClip(new Circle(largura / 2, altura / 2,
                Math.min(largura, altura) / 2));
    }
}
