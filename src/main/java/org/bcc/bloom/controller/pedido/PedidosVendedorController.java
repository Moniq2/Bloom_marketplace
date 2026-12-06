package org.bcc.bloom.controller.pedido;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Pedido;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.model.Vendedor;
import org.bcc.bloom.service.PedidoService;
import org.bcc.bloom.service.ProdutoService;
import org.bcc.bloom.service.UsuarioService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PedidosVendedorController {
    private static final int PEDIDOS_POR_VEZ = 5;
    private static final int COMPRADORES_POR_PAGINA = 100;
    @FXML private ScrollPane rolagem;
    @FXML private VBox listaPedidos;
    @FXML private Label rotuloSemResultado;
    @FXML private VBox rodapeLista;
    @FXML private Button botaoVerMais;
    @FXML private Label rotuloContagem;

    private final UsuarioService usuarioService;
    private final PedidoService pedidoService;
    private final ProdutoService produtoService;
    private Vendedor vendedor;
    private String filtroAtual = "TODOS";
    private List<PedidoDaLoja> pedidos = new ArrayList<>();
    private List<PedidoDaLoja> pedidosFiltrados = new ArrayList<>();
    private int quantidadeExibida;

    public PedidosVendedorController() {
        this(new UsuarioService(), new PedidoService(), new ProdutoService());
    }

    public PedidosVendedorController(UsuarioService usuarioService, PedidoService pedidoService,
                                     ProdutoService produtoService) {
        this.usuarioService = usuarioService;
        this.pedidoService = pedidoService;
        this.produtoService = produtoService;
    }

    public void setVendedor(Vendedor vendedor) {
        this.vendedor = vendedor;
        carregarPedidos();
    }

    private void carregarPedidos() {
        pedidos = new ArrayList<>();
        if (vendedor == null || vendedor.getLoja() == null || vendedor.getLoja().getId() == null) {
            atualizarLista();
            return;
        }

        try {
            long lojaId = vendedor.getLoja().getId();
            int totalProdutos = produtoService.contarProdutosDaLoja(lojaId);
            if (totalProdutos == 0) {
                atualizarLista();
                return;
            }

            Set<Long> idsProdutosDaLoja = new HashSet<>();
            for (Produto produto : produtoService.listarProdutosDaLoja(lojaId, 0, totalProdutos)) {
                if (produto.getId() != null) {
                    idsProdutosDaLoja.add(produto.getId());
                }
            }

            int totalCompradores = usuarioService.contarCompradores();
            int paginas = (totalCompradores + COMPRADORES_POR_PAGINA - 1) / COMPRADORES_POR_PAGINA;
            for (int pagina = 0; pagina < paginas; pagina++) {
                for (Comprador comprador : usuarioService.listarCompradores(pagina, COMPRADORES_POR_PAGINA)) {
                    if (comprador.getId() == null) {
                        continue;
                    }
                    for (Pedido pedido : pedidoService.listarPorComprador(comprador.getId())) {
                        List<Produto> produtosDaLoja = pedido.getProdutos().stream()
                                .filter(produto -> produto.getId() != null && idsProdutosDaLoja.contains(produto.getId()))
                                .toList();
                        if (!produtosDaLoja.isEmpty()) {
                            double totalDaLoja = produtosDaLoja.stream().mapToDouble(Produto::getPrecoPorMedida).sum();
                            Pedido pedidoDaLoja = new Pedido(pedido.getId(), comprador, totalDaLoja,
                                    new ArrayList<>(produtosDaLoja));
                            pedidoDaLoja.setStatus(pedido.getStatus());
                            pedidoDaLoja.setData(pedido.getData());
                            pedidos.add(new PedidoDaLoja(pedidoDaLoja, comprador, produtosDaLoja));
                        }
                    }
                }
            }
            pedidos.sort(Comparator.comparingLong((PedidoDaLoja linha) -> linha.pedido().getId()).reversed());
            pedidosFiltrados = filtrarPedidos();
            atualizarLista();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Pedidos", mensagemErro(e));
            pedidos = new ArrayList<>();
            pedidosFiltrados = new ArrayList<>();
            atualizarLista();
        }
    }

    @FXML
    private void aoClicarFiltro(ActionEvent event) {
        ToggleButton selecionado = (ToggleButton) event.getSource();
        if (selecionado.getUserData() != null) {
            filtroAtual = selecionado.getUserData().toString();
            pedidosFiltrados = filtrarPedidos();
            atualizarLista();
        }
    }

    @FXML
    private void aoClicarVerMais() {
        quantidadeExibida = Math.min(quantidadeExibida + PEDIDOS_POR_VEZ, pedidosFiltrados.size());
        renderizarPedidos();
    }

    private List<PedidoDaLoja> filtrarPedidos() {
        if ("TODOS".equals(filtroAtual)) {
            return new ArrayList<>(pedidos);
        }
        String status = statusPorFiltro(filtroAtual);
        return pedidos.stream()
                .filter(linha -> status != null && status.equals(buscarStatus(linha.pedido())))
                .toList();
    }

    private String statusPorFiltro(String filtro) {
        switch (filtro) {
            case "PREPARANDO": return "preparando";
            case "PRONTO": return "pronto";
            case "SAIU_PARA_ENTREGA": return "saiu para entrega";
            case "ENTREGUE": return "entregue";
            case "RECEBIDO": return "recebido";
            case "CANCELADO": return "cancelado";
            default: return null;
        }
    }

    private void atualizarLista() {
        pedidosFiltrados = filtrarPedidos();
        quantidadeExibida = Math.min(PEDIDOS_POR_VEZ, pedidosFiltrados.size());
        boolean semResultado = pedidosFiltrados.isEmpty();
        rotuloSemResultado.setVisible(semResultado);
        rotuloSemResultado.setManaged(semResultado);
        rodapeLista.setVisible(!semResultado);
        rodapeLista.setManaged(!semResultado);
        renderizarPedidos();
    }

    private void renderizarPedidos() {
        listaPedidos.getChildren().clear();
        for (int i = 0; i < quantidadeExibida; i++) {
            PedidoDaLoja linha = pedidosFiltrados.get(i);
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/pedido/CardPedidoVendedor.fxml"));
                Parent card = loader.load();
                CardPedidoVendedorController controller = loader.getController();
                controller.definirDados(linha.pedido(), linha.comprador(), linha.produtos(),
                        buscarStatus(linha.pedido()), this);
                listaPedidos.getChildren().add(card);
            } catch (IOException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Pedidos", "Não foi possível carregar um pedido.");
            }
        }
        botaoVerMais.setVisible(quantidadeExibida < pedidosFiltrados.size());
        botaoVerMais.setManaged(quantidadeExibida < pedidosFiltrados.size());
        rotuloContagem.setText("Mostrando " + quantidadeExibida + " de " + pedidosFiltrados.size() + " pedidos");
        rolagem.setVvalue(0);
    }

    public boolean atualizarStatus(Pedido pedido, String status) {
        if (vendedor == null || vendedor.getLoja() == null || vendedor.getLoja().getId() == null) {
            return false;
        }
        try {
            pedidoService.atualizarStatus(pedido.getId(), vendedor.getLoja().getId(), status);
            pedido.setStatus(status);
            return true;
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Status do pedido", mensagemErro(e));
            return false;
        }
    }

    private String buscarStatus(Pedido pedido) {
        return pedido.getStatus() == null ? "preparando" : pedido.getStatus();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    private String mensagemErro(RuntimeException e) {
        return e.getMessage() == null ? "Ocorreu um erro ao carregar os pedidos." : e.getMessage();
    }

    private record PedidoDaLoja(Pedido pedido, Comprador comprador, List<Produto> produtos) {}
}
