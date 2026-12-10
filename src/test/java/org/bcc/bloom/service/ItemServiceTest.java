package org.bcc.bloom.service;

import org.bcc.bloom.dao.ItemDAO;
import org.bcc.bloom.dao.ProdutoDAO;
import org.bcc.bloom.model.Categoria;
import org.bcc.bloom.model.ItemRegistro;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.model.UnidadeMedida;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ItemServiceTest {
    private FakeItemDAO itemDAO;
    private FakeProdutoDAO produtoDAO;
    private ItemService service;

    @BeforeEach
    void setUp() {
        itemDAO = new FakeItemDAO();
        produtoDAO = new FakeProdutoDAO();
        service = new ItemService(itemDAO, produtoDAO);
    }

    @Test
    void construtorRejeitaDaoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new ItemService(null, produtoDAO));
        assertThrows(IllegalArgumentException.class, () -> new ItemService(itemDAO, null));
    }

    @Test
    void criarValidaProdutoEstoqueEDelegaValorUnitario() {
        produtoDAO.produto = produto(2L, 6, 3.25);

        assertEquals(71L, service.criar(10, 2, 3));
        assertEquals(10L, itemDAO.carrinhoId);
        assertEquals(2L, itemDAO.produtoId);
        assertEquals(3, itemDAO.quantidade);
        assertEquals(new BigDecimal("3.25"), itemDAO.valorUnitario);
    }

    @Test
    void criarRejeitaIdsQuantidadeProdutoEstoqueEPrecoInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> service.criar(0, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> service.criar(1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> service.criar(1, 2, 0));

        produtoDAO.produto = null;
        assertThrows(IllegalArgumentException.class, () -> service.criar(1, 2, 1));
        produtoDAO.produto = produto(2L, 1, 2.0);
        assertThrows(IllegalArgumentException.class, () -> service.criar(1, 2, 2));
        produtoDAO.produto = produto(2L, 5, -1.0);
        assertThrows(IllegalArgumentException.class, () -> service.criar(1, 2, 1));
        produtoDAO.produto = produto(2L, 5, Double.NaN);
        assertThrows(IllegalArgumentException.class, () -> service.criar(1, 2, 1));
        assertEquals(0, itemDAO.criacoes);
    }

    @Test
    void criarConverteSQLException() {
        produtoDAO.produto = produto(2L, 5, 2.0);
        itemDAO.falhar = true;

        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.criar(1, 2, 1));

        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarPorIdDelegaERetornaRegistroEConverteSQLException() {
        ItemRegistro registro = new ItemRegistro(5, 2, 3, BigDecimal.ONE);
        itemDAO.registro = registro;
        assertSame(registro, service.buscarPorId(5));

        itemDAO.falhar = true;
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.buscarPorId(5));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void listarPorCarrinhoDelegaERetornaItensEConverteSQLException() {
        List<ItemRegistro> registros = List.of(new ItemRegistro(1, 2, 1, BigDecimal.TEN));
        itemDAO.registros = registros;
        assertSame(registros, service.listarPorCarrinho(9));

        itemDAO.falhar = true;
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.listarPorCarrinho(9));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void atualizarValidaEDelega() {
        service.atualizar(8, 4);
        assertEquals(8L, itemDAO.itemId);
        assertEquals(4, itemDAO.quantidade);
        assertThrows(IllegalArgumentException.class, () -> service.atualizar(0, 1));
        assertThrows(IllegalArgumentException.class, () -> service.atualizar(1, 0));

        itemDAO.falhar = true;
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.atualizar(1, 1));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void removerValidaEDelega() {
        service.remover(8);
        assertEquals(8L, itemDAO.itemRemovido);
        assertThrows(IllegalArgumentException.class, () -> service.remover(0));

        itemDAO.falhar = true;
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.remover(1));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    private Produto produto(Long id, int estoque, double preco) {
        Produto produto = new Produto("Maçã", "Descrição", estoque, preco,
                UnidadeMedida.KG, Categoria.FRUTAS, null);
        produto.setId(id);
        return produto;
    }

    private static class FakeItemDAO implements ItemDAO {
        private boolean falhar;
        private int criacoes;
        private long carrinhoId;
        private long produtoId;
        private int quantidade;
        private BigDecimal valorUnitario;
        private long itemId;
        private long itemRemovido;
        private ItemRegistro registro;
        private List<ItemRegistro> registros = List.of();

        @Override
        public long adicionarItem(long carrinhoId, long produtoId, int quantidade, BigDecimal valorUnitario)
                throws SQLException {
            verificarFalha();
            criacoes++;
            this.carrinhoId = carrinhoId;
            this.produtoId = produtoId;
            this.quantidade = quantidade;
            this.valorUnitario = valorUnitario;
            return 71L;
        }

        @Override
        public List<ItemRegistro> listarPorCarrinho(long carrinhoId) throws SQLException {
            verificarFalha();
            return registros;
        }

        @Override
        public ItemRegistro buscarPorId(long itemId) throws SQLException {
            verificarFalha();
            return registro;
        }

        @Override
        public void atualizarQuantidade(long itemId, int novaQuantidade) throws SQLException {
            verificarFalha();
            this.itemId = itemId;
            this.quantidade = novaQuantidade;
        }

        @Override
        public void removerItem(long itemId) throws SQLException {
            verificarFalha();
            itemRemovido = itemId;
        }

        @Override
        public void esvaziarCarrinho(long carrinhoId) throws SQLException {
            verificarFalha();
        }

        private void verificarFalha() throws SQLException {
            if (falhar) throw new SQLException("Falha simulada");
        }
    }

    private static class FakeProdutoDAO implements ProdutoDAO {
        private Produto produto;
        @Override public void salvar(Produto produto, long lojaId) { }
        @Override public Produto buscarPorId(long id) { return produto; }
        @Override public List<Produto> listarPaginado(int pagina, int tamanho) { return List.of(); }
        @Override public List<Produto> buscarPorTexto(String texto, int pagina, int tamanho) { return List.of(); }
        @Override public List<Produto> listarPorLoja(Long lojaId, int pagina, int tamanho) { return List.of(); }
        @Override public List<Produto> listarPorCategoria(Categoria categoria, int pagina, int tamanho) { return List.of(); }
        @Override public int contarTotal() { return 0; }
        @Override public int contarPorTexto(String texto) { return 0; }
        @Override public int contarPorLoja(Long lojaId) { return 0; }
        @Override public void atualizar(Produto produto) { }
        @Override public void atualizarEstoque(long id, int novoEstoque) { }
        @Override public void remover(long id) { }
        @Override public List<Produto> listarPorIds(List<Long> ids) { return List.of(); }
    }
}
