package org.bcc.bloom.controller.carrinho;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.bcc.bloom.dto.CarrinhoDTO;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Item;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.controller.pedido.FinalizacaoCompraController;
import org.bcc.bloom.service.CarrinhoService;
import org.bcc.bloom.util.Navegador;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class CarrinhoController {
    @FXML
    private VBox conteudoCarrinho;
    @FXML
    private VBox estadoVazio;
    @FXML
    private Label rotuloQuantidade;
    @FXML
    private ScrollPane rolagem;
    @FXML
    private VBox listaLojas;
    @FXML
    private TextField campoCupom;
    @FXML
    private VBox resumoDoPedidoBox;

    @FXML
    private Label rotuloMensagemCupom;
    @FXML
    private Label rotuloSubtotal;
    @FXML
    private Label rotuloEntrega;
    @FXML
    private Label rotuloTotal;
    @FXML
    private Button botaoFinalizar;

    private Optional<CarrinhoDTO> infoDoCarrinho = Optional.empty();
    private final CarrinhoService carrinhoService = new CarrinhoService();
    private Comprador comprador;
    private final Map<Long, ItemCarrinhoController> itensExibidos = new LinkedHashMap<>();


    private String formatarPreco(double valor) {
        return String.format(Locale.of("pt", "BR"), "R$ %.2f", valor);
    }

    public void setup(Comprador comprador) {
        this.comprador = comprador;
        atualizarTela();
    }

    private void carregarItens(){
        if (comprador == null || comprador.getId() == null) {
            infoDoCarrinho = Optional.empty();
            return;
        }
        try {
            Long carrinhoId = carrinhoService.buscarOuCriarParaComprador(comprador);
            infoDoCarrinho = carrinhoService.buscarItens(carrinhoId);
        }
        catch (Exception e){
            mostrarAlerta(Alert.AlertType.ERROR, "Erro no carrinho", mensagemErro(e));
            infoDoCarrinho = Optional.empty();
        }
    }

    private void mostrarItens(){
        resetarTela();

        if (comprador == null || infoDoCarrinho.isEmpty() || infoDoCarrinho.get().isEmpty()) {
            botaoFinalizar.setDisable(true);
            estadoVazio.setManaged(true);
            estadoVazio.setVisible(true);
            resumoDoPedidoBox.setVisible(false);
            resumoDoPedidoBox.setManaged(false);
            rotuloQuantidade.setText("0 itens");
            rotuloSubtotal.setText(formatarPreco(0));
            rotuloEntrega.setText(formatarPreco(0));
            rotuloTotal.setText(formatarPreco(0));
            return;
        }

        itensExibidos.clear();
        for (Item item : infoDoCarrinho.get().getItens()) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/carrinho/ItemCarrinho.fxml"));
                Parent root = loader.load();
                ItemCarrinhoController controller = loader.getController();
                controller.definirDados(item);
                controller.definirControladorCarrinho(this);
                listaLojas.getChildren().add(root);
                itensExibidos.put(item.getId(), controller);
            }
            catch (IOException e){
                mostrarAlerta(Alert.AlertType.ERROR, "Carrinho", "Não foi possível carregar um item do carrinho.");
            }
        }
        atualizarResumoSelecao();
    }

    private void resetarTela(){
        listaLojas.getChildren().clear();
        itensExibidos.clear();
        estadoVazio.setManaged(false);
        estadoVazio.setVisible(false);

        resumoDoPedidoBox.setVisible(true);
        resumoDoPedidoBox.setManaged(true);
    }

    @FXML
    private void aoClicarFinalizar(){
        if (comprador == null || infoDoCarrinho.isEmpty() || infoDoCarrinho.get().isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Finalizar pedido", "Adicione produtos ao carrinho antes de continuar.");
            return;
        }
        List<Item> selecionados = itensExibidos.values().stream()
                .filter(ItemCarrinhoController::isSelecionado)
                .map(ItemCarrinhoController::getItem)
                .toList();
        if (selecionados.isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Finalizar pedido", "Selecione ao menos um produto.");
            return;
        }
        List<Produto> produtosSelecionados = selecionados.stream()
                .map(Item::getProduto)
                .filter(java.util.Objects::nonNull)
                .toList();
        CarrinhoDTO carrinhoSelecionado = new CarrinhoDTO(produtosSelecionados, selecionados);
        FinalizacaoCompraController controller = Navegador.trocarTela("/fxml/pedido/FinalizacaoCompra.fxml");
        controller.setup(comprador, carrinhoSelecionado);
    }

    @FXML
    private void aoClicarAplicarCupom(){
        rotuloMensagemCupom.setText("Cupom não encontrado.");
        rotuloMensagemCupom.setManaged(true);
        rotuloMensagemCupom.setVisible(true);
    }

    @FXML
    private void aoClicarContinuarComprando() {
        Navegador.trocarTela("/fxml/loja/Lojas.fxml");
    }

    public void atualizarTela() {
        carregarItens();
        mostrarItens();
    }

    public void atualizarResumoSelecao() {
        int quantidade = 0;
        double total = 0;
        for (ItemCarrinhoController controller : itensExibidos.values()) {
            if (controller.isSelecionado()) {
                quantidade += controller.getItem().getQuantidade();
                total += controller.getItem().getSubtotal();
            }
        }
        rotuloQuantidade.setText(quantidade + (quantidade == 1 ? " item selecionado" : " itens selecionados"));
        rotuloSubtotal.setText(formatarPreco(total));
        rotuloEntrega.setText(formatarPreco(0));
        rotuloTotal.setText(formatarPreco(total));
        botaoFinalizar.setDisable(quantidade == 0);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    private String mensagemErro(Exception e) {
        return e.getMessage() == null ? "Ocorreu um erro ao carregar o carrinho." : e.getMessage();
    }
}
