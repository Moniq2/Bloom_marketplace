package org.bcc.bloom.controller.vendedor;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import org.bcc.bloom.controller.loja.LojaSignupController;
import org.bcc.bloom.model.Vendedor;
import org.bcc.bloom.service.UsuarioService;
import org.bcc.bloom.util.Navegador;

public class VendedorSignupController {
    private final UsuarioService usuarioService;
    @FXML
    private Label rotuloErro;
    public VendedorSignupController() {
        this.usuarioService = new UsuarioService();
    }

    public VendedorSignupController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @FXML
    private TextField campoNome;
    @FXML
    private TextField campoEmail;
    @FXML
    private TextField campoCNPJ;
    @FXML
    private TextField campoCelular;
    @FXML
    private TextField campoSenha1;
    @FXML
    private TextField campoSenha2;

    @FXML
    private void voltar(ActionEvent event) {
        Navegador.abrirPagina(event, "/fxml/login/LoginPage.fxml");
    }

    @FXML
    private void cadastrar(ActionEvent event) {
        esconderErro();
        String nome = campoNome.getText();
        String email = campoEmail.getText();
        String cnpj = campoCNPJ.getText();
        String celular = campoCelular.getText();
        String senha1 = campoSenha1.getText();
        String senha2 = campoSenha2.getText();

        if (!senha1.equals(senha2)) {
            mostrarErro("As senhas precisam ser iguais.");
            return;
        }

        try {
            if (celular == null || celular.replaceAll("\\D", "").length() < 10
                    || celular.replaceAll("\\D", "").length() > 11) {
                mostrarErro("Digite um celular com DDD (10 ou 11 números).");
                return;
            }
            Vendedor vendedor = usuarioService.cadastrarVendedor(nome, email, senha1, cnpj, celular);
            LojaSignupController controller = Navegador.abrirPagina(event, "/fxml/loja/LojaSignup.fxml");
            controller.setVendedor(vendedor);
        }
        catch (Exception e) {
            mostrarErro(e.getMessage());
        }
    }

    private void mostrarErro(String mensagem) {
        rotuloErro.setText(mensagem);
        rotuloErro.setVisible(true);
        rotuloErro.setManaged(true);
    }

    private void esconderErro() {
        rotuloErro.setVisible(false);
        rotuloErro.setManaged(false);
    }
}
