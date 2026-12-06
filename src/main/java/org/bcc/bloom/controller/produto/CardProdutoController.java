package org.bcc.bloom.controller.produto;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import org.bcc.bloom.controller.loja.MinhaLojaController;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.util.ImagemProduto;

import java.util.Locale;

public class CardProdutoController {

    @FXML
    private ImageView imagemProduto;

    @FXML
    private Button botaoEditar;

    @FXML
    private Label rotuloNome;

    @FXML
    private Label rotuloPreco;

    @FXML
    private Label rotuloEstoque;

    @FXML
    private Label rotuloStatus;

    private Produto produto;
    private MinhaLojaController controladorLoja;

    @FXML
    private void initialize() {
        ImagemProduto.arredondarTopo(imagemProduto, 190, 92, 14);
    }

    public void definirDados(Produto produto) {
        this.produto = produto;
        ImagemProduto.preencherRecortando(imagemProduto, ImagemProduto.fromBytes(produto.getImagemBytes()), 190, 92);
        rotuloNome.setText(produto.getNome());
        rotuloPreco.setText(String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f / %s",
                produto.getPrecoPorMedida(), produto.getUnidadeMedida()));
        rotuloEstoque.setText("Estoque: " + produto.getEstoque());
        boolean semEstoque = produto.getEstoque() == 0;
        rotuloStatus.setText(semEstoque ? "Sem estoque" : "Ativo");
        rotuloStatus.getStyleClass().removeAll("etiqueta-ativo", "etiqueta-sem-estoque");
        rotuloStatus.getStyleClass().add(semEstoque ? "etiqueta-sem-estoque" : "etiqueta-ativo");
        botaoEditar.setDisable(false);
    }

    public void definirControladorLoja(MinhaLojaController controladorLoja) {
        this.controladorLoja = controladorLoja;
    }

    @FXML
    private void aoClicarEditar(ActionEvent event) {
        if (controladorLoja != null && produto != null) {
            controladorLoja.abrirEdicaoProduto(produto, event);
        }
    }
}
