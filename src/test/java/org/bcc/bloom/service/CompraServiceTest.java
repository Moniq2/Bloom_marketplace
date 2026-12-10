package org.bcc.bloom.service;

import org.bcc.bloom.dao.CompraDAO;
import org.bcc.bloom.exception.ErroBancoDadosException;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.model.Vendedor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class CompraServiceTest {
    private FakeCompraDAO dao;
    private CompraService service;

    @BeforeEach
    void setUp() {
        dao = new FakeCompraDAO();
        service = new CompraService(dao);
    }

    @Test
    void construtorRejeitaDaoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new CompraService(null));
    }

    @Test
    void realizarCompraDelegaIdsEQuantidadeAoDao() {
        service.realizarCompra(comprador(1L), produto(2L), vendedor(3L), 4);

        assertEquals(1L, dao.compradorId);
        assertEquals(2L, dao.produtoId);
        assertEquals(3L, dao.vendedorId);
        assertEquals(4, dao.quantidade);
        assertEquals(1, dao.chamadas);
    }

    @Test
    void realizarCompraRejeitaEntidadesAusentes() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.realizarCompra(null, produto(2L), vendedor(3L), 1));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.realizarCompra(comprador(1L), null, vendedor(3L), 1));
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.realizarCompra(comprador(1L), produto(2L), null, 1));
        assertEquals(0, dao.chamadas);
    }

    @Test
    void realizarCompraRejeitaIdsEQuantidadeInvalidos() {
        assertThrows(ValorInvalidoException.class,
                () -> service.realizarCompra(comprador(null), produto(2L), vendedor(3L), 1));
        assertThrows(ValorInvalidoException.class,
                () -> service.realizarCompra(comprador(0L), produto(2L), vendedor(3L), 1));
        assertThrows(ValorInvalidoException.class,
                () -> service.realizarCompra(comprador(1L), produto(-1L), vendedor(3L), 1));
        assertThrows(ValorInvalidoException.class,
                () -> service.realizarCompra(comprador(1L), produto(2L), vendedor(null), 1));
        assertThrows(ValorInvalidoException.class,
                () -> service.realizarCompra(comprador(1L), produto(2L), vendedor(3L), 0));
        assertEquals(0, dao.chamadas);
    }

    @Test
    void realizarCompraConverteFalhaSql() {
        dao.falhar = true;

        ErroBancoDadosException erro = assertThrows(
                ErroBancoDadosException.class,
                () -> service.realizarCompra(comprador(1L), produto(2L), vendedor(3L), 1)
        );

        assertTrue(erro.getMessage().contains("Falha simulada"));
    }

    private Comprador comprador(Long id) {
        Comprador comprador = new Comprador();
        comprador.setId(id);
        return comprador;
    }

    private Produto produto(Long id) {
        Produto produto = new Produto();
        produto.setId(id);
        return produto;
    }

    private Vendedor vendedor(Long id) {
        Vendedor vendedor = new Vendedor();
        vendedor.setId(id);
        return vendedor;
    }

    private static class FakeCompraDAO implements CompraDAO {
        private long compradorId;
        private long produtoId;
        private long vendedorId;
        private int quantidade;
        private int chamadas;
        private boolean falhar;

        @Override
        public long realizarCompra(long compradorId, long produtoId, long vendedorId, int quantidade)
                throws SQLException {
            if (falhar) throw new SQLException("Falha simulada");
            this.compradorId = compradorId;
            this.produtoId = produtoId;
            this.vendedorId = vendedorId;
            this.quantidade = quantidade;
            chamadas++;
            return 1L;
        }
    }
}
