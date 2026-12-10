package org.bcc.bloom.service;

import org.bcc.bloom.dao.LojaDAO;
import org.bcc.bloom.exception.CampoObrigatorioException;
import org.bcc.bloom.exception.VendedorNaoCadastradoException;
import org.bcc.bloom.exception.VendedorNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Loja;
import org.bcc.bloom.model.Vendedor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LojaServiceTest {
    private FakeLojaDAO dao;
    private LojaService service;

    @BeforeEach
    void setUp() {
        dao = new FakeLojaDAO();
        service = new LojaService(dao);
    }

    @Test
    void construtorRejeitaDaoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new LojaService(null));
    }

    @Test
    void cadastrarLojaValidaDadosSalvaEAssociaAoVendedor() {
        Vendedor vendedor = vendedor(17L);
        byte[] capa = {1, 2};

        Loja loja = service.cadastrarLoja(vendedor, "  Feira Bloom  ", "Descrição", capa);

        assertEquals("Feira Bloom", loja.getNome());
        assertEquals("Descrição", loja.getDescricao());
        assertSame(capa, loja.getCapa());
        assertSame(loja, vendedor.getLoja());
        assertSame(loja, dao.lojaSalva);
        assertEquals(17L, dao.vendedorIdSalvo);
    }

    @Test
    void cadastrarLojaRejeitaVendedorAusenteOuNaoCadastrado() {
        assertThrows(VendedorNaoEncontradoException.class,
                () -> service.cadastrarLoja(null, "Loja", "Descrição", null));
        assertThrows(VendedorNaoCadastradoException.class,
                () -> service.cadastrarLoja(vendedor(null), "Loja", "Descrição", null));
        assertEquals(0, dao.salvamentos);
    }

    @Test
    void cadastrarLojaRejeitaNomeEmBranco() {
        assertThrows(CampoObrigatorioException.class,
                () -> service.cadastrarLoja(vendedor(1L), "  ", "Descrição", null));
        assertEquals(0, dao.salvamentos);
    }

    @Test
    void listarLojasDelegaPaginacao() {
        List<Loja> lojas = List.of(new Loja());
        dao.lojas = lojas;

        assertSame(lojas, service.listarLojas(2, 8));
        assertEquals(2, dao.pagina);
        assertEquals(8, dao.tamanho);
    }

    @Test
    void buscarPorIdEPorVendedorDelegamAoDao() {
        Loja loja = new Loja();
        dao.lojaEncontrada = loja;

        assertSame(loja, service.buscarPorId(4));
        assertEquals(4L, dao.idConsultado);
        assertSame(loja, service.buscarPorVendedor(12));
        assertEquals(12L, dao.vendedorIdConsultado);
        assertThrows(ValorInvalidoException.class, () -> service.buscarPorVendedor(0));
    }

    @Test
    void atualizarRemoverEContarDelegamAoDao() {
        Loja loja = new Loja();
        dao.total = 11;

        service.atualizar(loja);
        service.remover(5);

        assertSame(loja, dao.lojaAtualizada);
        assertEquals(5L, dao.idRemovido);
        assertEquals(11, service.contarLojas());
        assertThrows(IllegalArgumentException.class, () -> service.atualizar(null));
    }

    @Test
    void totalDePaginasArredondaParaCimaEValidaTamanho() {
        dao.total = 11;

        assertEquals(3, service.totalDePaginas(5));
        assertEquals(11, service.totalDePaginas(1));
        assertThrows(ValorInvalidoException.class, () -> service.totalDePaginas(0));
        assertThrows(ValorInvalidoException.class, () -> service.totalDePaginas(-1));
    }

    private Vendedor vendedor(Long id) {
        Vendedor vendedor = new Vendedor();
        vendedor.setId(id);
        return vendedor;
    }

    private static class FakeLojaDAO implements LojaDAO {
        private Loja lojaSalva;
        private long vendedorIdSalvo;
        private int salvamentos;
        private Loja lojaEncontrada;
        private long idConsultado;
        private long vendedorIdConsultado;
        private int pagina;
        private int tamanho;
        private List<Loja> lojas = List.of();
        private Loja lojaAtualizada;
        private long idRemovido;
        private int total;

        @Override
        public void salvar(Loja loja, long vendedorId) {
            lojaSalva = loja;
            vendedorIdSalvo = vendedorId;
            salvamentos++;
        }

        @Override
        public Loja buscarPorId(long id) {
            idConsultado = id;
            return lojaEncontrada;
        }

        @Override
        public Loja buscarPorVendedor(long vendedorId) {
            vendedorIdConsultado = vendedorId;
            return lojaEncontrada;
        }

        @Override
        public List<Loja> listarPaginado(int pagina, int tamanho) {
            this.pagina = pagina;
            this.tamanho = tamanho;
            return lojas;
        }

        @Override public int contarTotalLojas() { return total; }
        @Override public void atualizar(Loja loja) { lojaAtualizada = loja; }
        @Override public void remover(long id) { idRemovido = id; }
    }
}
