package org.bcc.bloom.util;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

public final class Toast {
    private static Popup atual;

    private Toast() {}

    public static void sucesso(Node referencia, String mensagem) {
        if (referencia == null || referencia.getScene() == null) return;
        Window janela = referencia.getScene().getWindow();
        if (janela == null || !janela.isShowing()) return;

        if (atual != null) atual.hide();
        Popup popup = new Popup();
        Label texto = new Label("✓  " + mensagem);
        texto.setStyle("-fx-background-color: #5B7B3A; -fx-background-radius: 10; "
                + "-fx-text-fill: #F7F1E3; -fx-font-family: 'Nunito'; -fx-font-size: 14px; "
                + "-fx-padding: 12 18 12 18;");
        StackPane conteudo = new StackPane(texto);
        conteudo.setAlignment(Pos.CENTER);
        popup.getContent().add(conteudo);
        popup.setAutoHide(true);
        popup.show(janela);
        popup.setX(janela.getX() + (janela.getWidth() - popup.getWidth()) / 2);
        popup.setY(janela.getY() + janela.getHeight() - popup.getHeight() - 32);
        atual = popup;

        Timeline tempo = new Timeline(new KeyFrame(Duration.seconds(2.2), event -> {
            popup.hide();
            if (atual == popup) atual = null;
        }));
        tempo.play();
    }
}
