package org.bcc.bloom.util;

import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

public final class DialogoDeposito {
    private DialogoDeposito() {}

    public static Optional<Long> solicitarValorEmCentavos() {
        TextInputDialog dialogo = new TextInputDialog();
        dialogo.setTitle("Adicionar saldo");
        dialogo.setHeaderText("Deposite até R$ 100,00 por operação");
        dialogo.setContentText("Valor em reais (ex.: 25,50):");

        Optional<String> entrada = dialogo.showAndWait();
        if (entrada.isEmpty()) return Optional.empty();

        try {
            String valor = entrada.get().trim().replace("R$", "").replace(" ", "");
            if (valor.contains(",")) {
                valor = valor.replace(".", "").replace(',', '.');
            }
            BigDecimal reais = new BigDecimal(valor).setScale(2, RoundingMode.UNNECESSARY);
            return Optional.of(reais.movePointRight(2).longValueExact());
        } catch (NumberFormatException | ArithmeticException e) {
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Valor inválido");
            alerta.setHeaderText(null);
            alerta.setContentText("Informe um valor válido com até duas casas decimais, por exemplo 25,50.");
            alerta.showAndWait();
            return Optional.empty();
        }
    }
}
