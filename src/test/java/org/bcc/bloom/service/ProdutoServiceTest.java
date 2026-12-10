package org.bcc.bloom.service;

import org.bcc.bloom.dao.ProdutoDAO;
import org.bcc.bloom.exception.CampoObrigatorioException;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Categoria;
import org.bcc.bloom.model.Loja;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.model.UnidadeMedida;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProdutoServiceTest {
    private FakeProdutoDAO dao;
    private ProdutoService service;

    @BeforeEach
    void setUp() {
        dao = new FakeProdutoDAO();
        service = new ProdutoService(dao);
    }

    @Test
    void construtorRejeitaDaoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new ProdutoService(null));
    }

    @Test
    void cadastrarProdutoPersisteEAssociaProdutoNaLoja() {
        Loja loja = loja(5L);
        byte[] imagem = {1, 2};

        Produto produto = service.cadastrarProduto(loja, "  Maçã  ", "  Vermelha  ", 12,
                4.5, UnidadeMedida.KG, Categoria.FRUTAS, imagem);

        assertEquals("Maçã", produto.getNome());
        assertEquals("Vermelha", produto.getDescricao());
        assertEquals(12, produto.getEstoque());
        assertEquals(4.5, produto.getPrecoPorMedida());
        assertSame(imagem, produto.getImagemBytes());
        assertSame(produto, dao.produtoSalvo);
        assertEquals(5L, dao.lojaIdSalva);
        assertTrue(loja.getProdutos().contains(produto));
    }

    @Test
    void cadastrarProdutoValidaLojaCamposPrecoEEstoque() {
        Loja lojaNaoCadastrada = loja(null);
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.cadastrarProduto(null, "Maçã", "Vermelha", 2, 1,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.cadastrarProduto(lojaNaoCadastrada, "Maçã", "Vermelha", 2, 1,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertThrows(CampoObrigatorioException.class,
                () -> service.cadastrarProduto(loja(1L), " ", "Vermelha", 2, 1,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertThrows(CampoObrigatorioException.class,
                () -> service.cadastrarProduto(loja(1L), "Maçã", " ", 2, 1,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertThrows(CampoObrigatorioException.class,
                () -> service.cadastrarProduto(loja(1L), "Maçã", "Vermelha", 2, 1,
                        UnidadeMedida.KG, null, null));
        assertThrows(CampoObrigatorioException.class,
                () -> service.cadastrarProduto(loja(1L), "Maçã", "Vermelha", 2, 1,
                        null, Categoria.FRUTAS, null));
        assertThrows(ValorInvalidoException.class,
                () -> service.cadastrarProduto(loja(1L), "Maçã", "Vermelha", 2, 0,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertThrows(ValorInvalidoException.class,
                () -> service.cadastrarProduto(loja(1L), "Maçã", "Vermelha", 2, Double.POSITIVE_INFINITY,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertThrows(ValorInvalidoException.class,
                () -> service.cadastrarProduto(loja(1L), "Maçã", "Vermelha", -1, 1,
                        UnidadeMedida.KG, Categoria.FRUTAS, null));
        assertNull(dao.produtoSalvo);
    }

    @Test
    void listarProdutosValidaPaginacaoEDelega() {
        List<Produto> produtos = List.of(new Produto());
        dao.produtos = produtos;

        assertSame(produtos, service.listarProdutos(2, 10));
        assertEquals(2, dao.pagina);
        assertEquals(10, dao.tamanho);
        assertThrows(ValorInvalidoException.class, () -> service.listarProdutos(-1, 10));
        assertThrows(ValorInvalidoException.class, () -> service.listarProdutos(0, 0));
    }

    @Test
    void buscarPorTextoUsaListagemParaTextoVazioOuPesquisaTrimada() {
        List<Produto> produtos = List.of(new Produto());
        dao.produtos = produtos;

        assertSame(produtos, service.buscarPorTexto("  ", 1, 5));
        assertEquals(1, dao.chamadasListagem);
        assertSame(produtos, service.buscarPorTexto("  maçã  ", 2, 7));
        assertEquals("maçã", dao.textoPesquisado);
        assertEquals(2, dao.pagina);
        assertEquals(7, dao.tamanho);
        assertThrows(ValorInvalidoException.class, () -> service.buscarPorTexto("a", -1, 5));
    }

    @Test
    void contarPorTextoEscolheContagemGeralOuFiltrada() {
        dao.total = 15;
        dao.totalBusca = 3;

        assertEquals(15, service.contarPorTexto(null));
        assertEquals(15, service.contarPorTexto(" "));
        assertEquals(3, service.contarPorTexto("  maçã "));
        assertEquals("maçã", dao.textoContado);
    }

    @Test
    void buscarPorIdRetornaProdutoETrataAusencia() {
        Produto produto = produto(4L);
        dao.produtoEncontrado = produto;

        assertSame(produto, service.buscarPorId(4));
        assertEquals(4L, dao.idConsultado);
        dao.produtoEncontrado = null;
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(4));
        assertThrows(ValorInvalidoException.class, () -> service.buscarPorId(0));
    }

    @Test
    void atualizarValidaProdutoNormalizaCamposEDelega() {
        Produto produto = produto(4L);
        produto.setNome("  Maçã  ");
        produto.setDescricao("  Vermelha  ");

        service.atualizar(produto);

        assertEquals("Maçã", produto.getNome());
        assertEquals("Vermelha", produto.getDescricao());
        assertSame(produto, dao.produtoAtualizado);
    }

    @Test
    void atualizarRejeitaDadosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> service.atualizar(null));
        Produto semId = produto(null);
        assertThrows(ValorInvalidoException.class, () -> service.atualizar(semId));
        Produto nomeAusente = produto(1L);
        nomeAusente.setNome(" ");
        assertThrows(CampoObrigatorioException.class, () -> service.atualizar(nomeAusente));
        Produto descricaoAusente = produto(1L);
        descricaoAusente.setDescricao(" ");
        assertThrows(CampoObrigatorioException.class, () -> service.atualizar(descricaoAusente));
        Produto categoriaAusente = produto(1L);
        categoriaAusente.setCategoria(null);
        assertThrows(CampoObrigatorioException.class, () -> service.atualizar(categoriaAusente));
        Produto unidadeAusente = produto(1L);
        unidadeAusente.setUnidadeMedida(null);
        assertThrows(CampoObrigatorioException.class, () -> service.atualizar(unidadeAusente));
        Produto precoInvalido = produto(1L);
        precoInvalido.setPrecoPorMedida(Double.NaN);
        assertThrows(ValorInvalidoException.class, () -> service.atualizar(precoInvalido));
        Produto estoqueInvalido = produto(1L);
        estoqueInvalido.setEstoque(-1);
        assertThrows(ValorInvalidoException.class, () -> service.atualizar(estoqueInvalido));
        assertNull(dao.produtoAtualizado);
    }

    @Test
    void atualizarEstoqueERemoverValidamIdEEstoque() {
        service.atualizarEstoque(4, 8);
        assertEquals(4L, dao.idAtualizadoEstoque);
        assertEquals(8, dao.estoqueAtualizado);
        service.remover(4);
        assertEquals(4L, dao.idRemovido);

        assertThrows(ValorInvalidoException.class, () -> service.atualizarEstoque(0, 1));
        assertThrows(ValorInvalidoException.class, () -> service.atualizarEstoque(1, -1));
        assertThrows(ValorInvalidoException.class, () -> service.remover(-1));
    }

    @Test
    void listarEContarProdutosDaLojaValidamIdEPaginacao() {
        List<Produto> produtos = List.of(new Produto());
        dao.produtos = produtos;
        dao.totalLoja = 6;

        assertSame(produtos, service.listarProdutosDaLoja(9L, 1, 4));
        assertEquals(9L, dao.lojaIdConsultada);
        assertEquals(6, service.contarProdutosDaLoja(9L));
        assertEquals(9L, dao.lojaIdContada);
        assertThrows(CampoObrigatorioException.class, () -> service.listarProdutosDaLoja(null, 0, 4));
        assertThrows(CampoObrigatorioException.class, () -> service.listarProdutosDaLoja(0L, 0, 4));
        assertThrows(ValorInvalidoException.class, () -> service.listarProdutosDaLoja(9L, -1, 4));
        assertThrows(CampoObrigatorioException.class, () -> service.contarProdutosDaLoja(null));
        assertThrows(CampoObrigatorioException.class, () -> service.contarProdutosDaLoja(0L));
    }

    @Test
    void listarPorCategoriaValidaCategoriaEPaginacao() {
        List<Produto> produtos = List.of(new Produto());
        dao.produtos = produtos;

        assertSame(produtos, service.listarPorCategoria(Categoria.FRUTAS, 2, 8));
        assertSame(Categoria.FRUTAS, dao.categoriaConsultada);
        assertThrows(CampoObrigatorioException.class, () -> service.listarPorCategoria(null, 0, 8));
        assertThrows(ValorInvalidoException.class, () -> service.listarPorCategoria(Categoria.FRUTAS, 0, 0));
    }

    @Test
    void contagemGeralETotalDePaginasUsamContagemDoDao() {
        dao.total = 11;

        assertEquals(11, service.contarProdutos());
        assertEquals(3, service.totalDePaginas(4));
        assertEquals(11, service.totalDePaginas(1));
        assertThrows(ValorInvalidoException.class, () -> service.totalDePaginas(0));
    }

    @Test
    void totalDePaginasDaLojaValidaTamanhoELoja() {
        dao.totalLoja = 10;

        assertEquals(4, service.totalDePaginasDaLoja(3L, 3));
        assertThrows(ValorInvalidoException.class, () -> service.totalDePaginasDaLoja(3L, 0));
        assertThrows(CampoObrigatorioException.class, () -> service.totalDePaginasDaLoja(null, 3));
    }

    private Loja loja(Long id) {
        Loja loja = new Loja();
        loja.setId(id);
        return loja;
    }

    private Produto produto(Long id) {
        Produto produto = new Produto("Maçã", "Vermelha", 10, 2.5,
                UnidadeMedida.KG, Categoria.FRUTAS, null);
        produto.setId(id);
        return produto;
    }

    private static class FakeProdutoDAO implements ProdutoDAO {
        private Produto produtoSalvo;
        private long lojaIdSalva;
        private Produto produtoEncontrado;
        private long idConsultado;
        private List<Produto> produtos = List.of();
        private int pagina;
        private int tamanho;
        private int chamadasListagem;
        private String textoPesquisado;
        private String textoContado;
        private Categoria categoriaConsultada;
        private Long lojaIdConsultada;
        private Long lojaIdContada;
        private int total;
        private int totalBusca;
        private int totalLoja;
        private Produto produtoAtualizado;
        private long idAtualizadoEstoque;
        private int estoqueAtualizado;
        private long idRemovido;

        @Override public void salvar(Produto produto, long lojaId) { produtoSalvo = produto; lojaIdSalva = lojaId; }
        @Override public Produto buscarPorId(long id) { idConsultado = id; return produtoEncontrado; }
        @Override public List<Produto> listarPaginado(int pagina, int tamanho) {
            this.pagina = pagina; this.tamanho = tamanho; chamadasListagem++; return produtos;
        }
        @Override public List<Produto> buscarPorTexto(String texto, int pagina, int tamanho) {
            textoPesquisado = texto; this.pagina = pagina; this.tamanho = tamanho; return produtos;
        }
        @Override public List<Produto> listarPorLoja(Long lojaId, int pagina, int tamanho) {
            lojaIdConsultada = lojaId; this.pagina = pagina; this.tamanho = tamanho; return produtos;
        }
        @Override public List<Produto> listarPorCategoria(Categoria categoria, int pagina, int tamanho) {
            categoriaConsultada = categoria; this.pagina = pagina; this.tamanho = tamanho; return produtos;
        }
        @Override public int contarTotal() { return total; }
        @Override public int contarPorTexto(String texto) { textoContado = texto; return totalBusca; }
        @Override public int contarPorLoja(Long lojaId) { lojaIdContada = lojaId; return totalLoja; }
        @Override public void atualizar(Produto produto) { produtoAtualizado = produto; }
        @Override public void atualizarEstoque(long id, int novoEstoque) { idAtualizadoEstoque = id; estoqueAtualizado = novoEstoque; }
        @Override public void remover(long id) { idRemovido = id; }
        @Override public List<Produto> listarPorIds(List<Long> ids) { return List.of(); }
    }
}
