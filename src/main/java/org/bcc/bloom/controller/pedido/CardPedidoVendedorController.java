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
import java.util.ArrayList;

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
        campoStatus.getItems().setAll("Preparando", "Pronto", "Saiu para entrega", "Entregue");
        this.pedido = pedido;
        this.controladorPedidos = controladorPedidos;
        rotuloCliente.setText(comprador == null ? "Cliente" : comprador.getNome());
        String data = pedido.getData() == null ? "data não registrada"
                : pedido.getData().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        rotuloNumeroData.setText("Pedido #" + pedido.getId() + " · " + data);
        List<Produto> produtosUnicos = new ArrayList<>();
        List<Integer> quantidades = new ArrayList<>();
        for (Produto produto : produtos) {
            int indice = -1;
            for (int i = 0; i < produtosUnicos.size(); i++) {
                if (produtosUnicos.get(i).getId().equals(produto.getId())) {
                    indice = i;
                    break;
                }
            }
            if (indice == -1) {
                produtosUnicos.add(produto);
                quantidades.add(1);
            } else {
                quantidades.set(indice, quantidades.get(indice) + 1);
            }
        }
        StringBuilder resumo = new StringBuilder();
        for (int i = 0; i < produtosUnicos.size(); i++) {
            if (i > 0) resumo.append("\n");
            resumo.append(quantidades.get(i)).append("x ").append(produtosUnicos.get(i).getNome());
        }
        rotuloResumoItens.setText(resumo.toString());
        rotuloQuantidadeItens.setText(produtos.size() + (produtos.size() == 1 ? " item" : " itens"));
        String endereco = comprador == null ? null : comprador.getEndereco();
        rotuloEndereco.setText(endereco == null || endereco.isBlank()
                ? "Entrega: endereço não informado"
                : "Entrega: " + endereco);
        rotuloTotal.setText(String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", pedido.getValorTotal()));
        campoStatus.setValue(rotuloStatus(status));
        atualizarEtiqueta(rotuloStatus(status));
        boolean encerrado = "cancelado".equals(status) || "entregue".equals(status) || "recebido".equals(status);
        campoStatus.setDisable(encerrado);
        botaoAtualizar.setDisable(encerrado);
    }

    @FXML
    private void aoClicarAtualizar() {
        if (pedido == null || controladorPedidos == null || campoStatus.getValue() == null) {
            return;
        }
        String statusBanco = switch (campoStatus.getValue()) {
            case "Pronto" -> "pronto";
            case "Saiu para entrega" -> "saiu para entrega";
            case "Entregue" -> "entregue";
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
            case "entregue" -> "Entregue";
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
