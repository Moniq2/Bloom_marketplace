package org.bcc.bloom.controller.pedido;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Pedido;
import org.bcc.bloom.model.Produto;

import java.util.List;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

public class CardPedidoVendedorController {
    @FXML private Label rotuloCliente;
    @FXML private Label rotuloNumeroData;
    @FXML private Label rotuloStatus;
    @FXML private Label rotuloResumoItens;
    @FXML private Label rotuloQuantidadeItens;
    @FXML private Label rotuloEndereco;
    @FXML private Label rotuloTotal;
    @FXML private ComboBox<String> campoStatus;
    @FXML private Button botaoAtualizar;

    private Pedido pedido;
    private PedidosVendedorController controladorPedidos;

    public void definirDados(Pedido pedido, Comprador comprador, List<Produto> produtos,
                             String status, PedidosVendedorController controladorPedidos) {
        campoStatus.getItems().setAll("Preparando", "Pronto", "Saiu para entrega", "Recebido");
        this.pedido = pedido;
        this.controladorPedidos = controladorPedidos;
        rotuloCliente.setText(comprador == null ? "Cliente" : comprador.getNome());
        String data = pedido.getData() == null ? "data não registrada"
                : pedido.getData().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        rotuloNumeroData.setText("Pedido #" + pedido.getId() + " · " + data);
        rotuloResumoItens.setText(produtos.stream()
                .map(produto -> "1x " + produto.getNome())
                .collect(Collectors.joining("\n")));
        rotuloQuantidadeItens.setText(produtos.size() + (produtos.size() == 1 ? " item" : " itens"));
        String endereco = comprador == null ? null : comprador.getEndereco();
        rotuloEndereco.setText(endereco == null || endereco.isBlank()
                ? "Entrega: endereço não informado"
                : "Entrega: " + endereco);
        rotuloTotal.setText(String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", pedido.getValorTotal()));
        campoStatus.setValue(rotuloStatus(status));
        atualizarEtiqueta(rotuloStatus(status));
        boolean cancelado = "cancelado".equals(status);
        campoStatus.setDisable(cancelado);
        botaoAtualizar.setDisable(cancelado);
    }

    @FXML
    private void aoClicarAtualizar() {
        if (pedido == null || controladorPedidos == null || campoStatus.getValue() == null) {
            return;
        }
        String statusBanco = switch (campoStatus.getValue()) {
            case "Pronto" -> "pronto";
            case "Saiu para entrega" -> "saiu para entrega";
            case "Recebido" -> "recebido";
            default -> "preparando";
        };
        if (!controladorPedidos.atualizarStatus(pedido, statusBanco)) return;
        atualizarEtiqueta(campoStatus.getValue());
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Status do pedido");
        alerta.setHeaderText(null);
        alerta.setContentText("Status atualizado. O comprador já pode ver a mudança em Meus pedidos.");
        alerta.showAndWait();
    }

    private String rotuloStatus(String status) {
        return switch (status == null ? "preparando" : status) {
            case "pronto" -> "Pronto";
            case "saiu para entrega" -> "Saiu para entrega";
            case "recebido" -> "Recebido";
            case "cancelado" -> "Cancelado";
            default -> "Preparando";
        };
    }

    private void atualizarEtiqueta(String status) {
        rotuloStatus.setText(status);
        rotuloStatus.getStyleClass().removeAll(
                "etiqueta-pedido-andamento",
                "etiqueta-pedido-entregue",
                "etiqueta-pedido-cancelado"
        );
        if ("Cancelado".equals(status)) {
            rotuloStatus.getStyleClass().add("etiqueta-pedido-cancelado");
        } else if ("Recebido".equals(status)) {
            rotuloStatus.getStyleClass().add("etiqueta-pedido-entregue");
        } else {
            rotuloStatus.getStyleClass().add("etiqueta-pedido-andamento");
        }
    }
}
