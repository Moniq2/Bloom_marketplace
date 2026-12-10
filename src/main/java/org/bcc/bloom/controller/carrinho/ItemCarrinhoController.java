package org.bcc.bloom.controller.carrinho;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import org.bcc.bloom.model.Item;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.service.ItemService;
import org.bcc.bloom.util.ImagemProduto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ItemCarrinhoController {
    @FXML private CheckBox caixaSelecao;
    
    @FXML
    private ImageView imagemProduto;

    @FXML
    private Label rotuloNome;

    @FXML
    private Label rotuloPrecoUnitario;

    @FXML
    private Button botaoDiminuir;

    @FXML
    private Label rotuloQuantidade;

    @FXML
    private Button botaoAumentar;

    @FXML
    private Label rotuloSubtotal;

    @FXML
    private Button botaoRemover;
    
    private Item item;

    private final ItemService itemService = new ItemService();
    private final List<CarrinhoObserver> observers = new ArrayList<>();

    @FXML
    private void initialize() {
        ImagemProduto.arredondar(imagemProduto, 56, 56, 8);
    }

    public void definirDados(Item item) {
        this.item = item;
        Produto produto = item.getProduto();
        ImagemProduto.preencherRecortando(imagemProduto, produto == null ? null : ImagemProduto.fromBytes(produto.getImagemBytes()), 56, 56);

        rotuloNome.setText(produto == null ? "Produto" : produto.getNome());
        String unidade = produto == null || produto.getUnidadeMedida() == null
                ? "und"
                : produto.getUnidadeMedida().toString();
        rotuloPrecoUnitario.setText(formatarPreco(item.getValorUnitario()) + " / " + unidade);
        rotuloQuantidade.setText(String.valueOf(item.getQuantidade()));
        rotuloSubtotal.setText(formatarPreco(item.getSubtotal()));
        botaoAumentar.setDisable(produto == null || item.getQuantidade() >= produto.getEstoque());
        botaoDiminuir.setDisable(item.getQuantidade() <= 1);
    }

    public void adicionarObserver(CarrinhoObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removerObserver(CarrinhoObserver observer) {
        observers.remove(observer);
    }

    @FXML
    private void aoAlterarSelecao() {
        for (CarrinhoObserver observer : List.copyOf(observers)) {
            observer.aoAlterarSelecao();
        }
    }

    public boolean isSelecionado() {
        return caixaSelecao.isSelected();
    }

    public Item getItem() {
        return item;
    }

    @FXML
    private void aoClicarAumentar() {
        int novaQuantidade = item.getQuantidade() + 1;
        Produto produto = item.getProduto();
        if (produto != null && novaQuantidade > produto.getEstoque()) {
            mostrarErro("Não há estoque suficiente para este produto.");
            return;
        }
        atualizarQuantidade(novaQuantidade);
    }

    @FXML
    private void aoClicarDiminuir() {
        if (item.getQuantidade() > 1) {
            atualizarQuantidade(item.getQuantidade() - 1);
        }
    }

    @FXML
    private void aoClicarRemover() {
        try {
            itemService.remover(item.getId());
            notificarConteudoAlterado();
        } catch (RuntimeException e) {
            mostrarErro(e.getMessage());
        }
    }

    private void atualizarQuantidade(int quantidade) {
        try {
            itemService.atualizar(item.getId(), quantidade);
            notificarConteudoAlterado();
        } catch (RuntimeException e) {
            mostrarErro(e.getMessage());
        }
    }

    private void notificarConteudoAlterado() {
        for (CarrinhoObserver observer : List.copyOf(observers)) {
            observer.aoAlterarConteudo();
        }
    }

    private String formatarPreco(double valor) {
        return String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", valor);
    }

    private void mostrarErro(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Carrinho");
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem == null ? "Ocorreu um erro no carrinho." : mensagem);
        alerta.showAndWait();
    }
}
