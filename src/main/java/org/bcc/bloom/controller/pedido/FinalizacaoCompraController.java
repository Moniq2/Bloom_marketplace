package org.bcc.bloom.controller.pedido;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.bcc.bloom.controller.carrinho.CarrinhoController;
import org.bcc.bloom.dto.CarrinhoDTO;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Item;
import org.bcc.bloom.service.PedidoService;
import org.bcc.bloom.util.Navegador;

import java.util.List;
import java.util.Locale;

public class FinalizacaoCompraController {
    @FXML private VBox listaItens;
    @FXML private Label rotuloQuantidade;
    @FXML private Label rotuloSubtotal;
    @FXML private Label rotuloTotal;
    @FXML private Label rotuloSaldo;
    @FXML private Label rotuloEndereco;
    @FXML private Button botaoConfirmar;

    private Comprador comprador;
    private CarrinhoDTO carrinho;
    private final PedidoService pedidoService = new PedidoService();

    public void setup(Comprador comprador, CarrinhoDTO carrinho) {
        this.comprador = comprador;
        this.carrinho = carrinho;
        listaItens.getChildren().clear();

        for (Item item : carrinho.getItens()) {
            Label nome = new Label(item.getProduto().getNome());
            nome.getStyleClass().add("linha-resumo");
            Label detalhe = new Label(item.getQuantidade() + " × " + formatar(item.getValorUnitario()));
            detalhe.getStyleClass().add("subtitulo");
            Label subtotal = new Label(formatar(item.getSubtotal()));
            subtotal.getStyleClass().add("valor-resumo");
            VBox descricao = new VBox(4, nome, detalhe);
            HBox linha = new HBox(12, descricao, subtotal);
            linha.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            javafx.scene.layout.Region espaco = new javafx.scene.layout.Region();
            HBox.setHgrow(espaco, javafx.scene.layout.Priority.ALWAYS);
            linha.getChildren().add(2, espaco);
            linha.getStyleClass().add("resumo");
            listaItens.getChildren().add(linha);
        }

        atualizarResumo();
        rotuloSaldo.setText(formatar((comprador.getSaldo() == null ? 0 : comprador.getSaldo()) / 100.0));
        String endereco = comprador.getEndereco();
        rotuloEndereco.setText(endereco == null || endereco.isBlank()
                ? "Endereço não informado. Combine a entrega com a loja."
                : endereco);
    }

    private void atualizarResumo() {
        int quantidade = 0;
        double total = 0;
        for (Item item : carrinho.getItens()) {
            quantidade += item.getQuantidade();
            total += item.getSubtotal();
        }
        rotuloQuantidade.setText(quantidade + (quantidade == 1 ? " item" : " itens"));
        rotuloSubtotal.setText(formatar(total));
        rotuloTotal.setText(formatar(total));
    }

    private List<Long> itensSelecionados() {
        return carrinho.getItens().stream()
                .map(Item::getId)
                .toList();
    }

    @FXML
    private void aoClicarVoltar() {
        CarrinhoController controller = Navegador.trocarTela("/fxml/carrinho/Carrinho.fxml");
        controller.setup(comprador);
    }

    @FXML
    private void aoClicarConfirmar() {
        try {
            Long carrinhoId = comprador.getCarrinho_id();
            if (carrinhoId == null) throw new IllegalStateException("Não foi possível localizar o carrinho.");
            List<Long> itens = itensSelecionados();
            if (itens.isEmpty()) throw new IllegalStateException("Selecione ao menos um item para continuar.");

            long pedidoId = pedidoService.finalizarPedido(comprador, carrinhoId, itens);
            comprador.SetCarrinho_id(pedidoId + 1);
            Alert alerta = new Alert(Alert.AlertType.INFORMATION);
            alerta.setTitle("Pedido registrado");
            alerta.setHeaderText("Pedido #" + pedidoId + " realizado");
            alerta.setContentText("Nenhum valor foi cobrado. O estoque e o saldo do vendedor serão atualizados quando o pedido sair para entrega.");
            alerta.showAndWait();
            PedidosController controller = Navegador.trocarTela("/fxml/pedido/PedidosView.fxml");
            controller.setup(comprador);
        } catch (RuntimeException e) {
            Alert alerta = new Alert(Alert.AlertType.ERROR);
            alerta.setTitle("Finalizar pedido");
            alerta.setHeaderText("Não foi possível registrar o pedido");
            alerta.setContentText(e.getMessage());
            alerta.showAndWait();
        }
    }

    private String formatar(double valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %.2f", valor);
    }
}
