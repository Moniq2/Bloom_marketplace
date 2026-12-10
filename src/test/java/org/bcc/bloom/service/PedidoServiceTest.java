package org.bcc.bloom.service;

import org.bcc.bloom.dao.PedidoDAO;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Pedido;
import org.bcc.bloom.model.Vendedor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PedidoServiceTest {
    private FakePedidoDAO dao;
    private PedidoService service;

    @BeforeEach
    void setUp() {
        dao = new FakePedidoDAO();
        service = new PedidoService(dao);
    }

    @Test
    void construtorRejeitaDaoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new PedidoService(null));
    }

    @Test
    void criarPersistePedidoEAtualizaId() {
        Pedido pedido = pedido(comprador(7L), 34.5);
        dao.idCriado = 91L;

        assertSame(pedido, service.criar(pedido));
        assertEquals(91L, pedido.getId());
        assertEquals(7L, dao.compradorId);
        assertEquals(34.5, dao.valorTotal);
    }

    @Test
    void criarRejeitaPedidoInvalidoEConverteSQLException() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.criar(null));
        assertThrows(ValorInvalidoException.class, () -> service.criar(pedido(new Vendedor(), 1)));
        assertThrows(ValorInvalidoException.class, () -> service.criar(pedido(comprador(null), 1)));
        assertThrows(ValorInvalidoException.class, () -> service.criar(pedido(comprador(1L), -1)));
        assertThrows(ValorInvalidoException.class, () -> service.criar(pedido(comprador(1L), Double.NaN)));

        dao.falharEm = "criar";
        RuntimeException erro = assertThrows(RuntimeException.class,
                () -> service.criar(pedido(comprador(1L), 1)));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void finalizarPedidoValidaDadosEDelega() {
        Comprador comprador = comprador(7L);
        List<Long> itens = List.of(2L, 3L);
        dao.idCriado = 77L;

        assertEquals(77L, service.finalizarPedido(comprador, 9, itens));
        assertEquals(7L, dao.compradorId);
        assertEquals(9L, dao.carrinhoId);
        assertSame(itens, dao.itemIds);

        assertThrows(ValorInvalidoException.class, () -> service.finalizarPedido(null, 9, itens));
        assertThrows(ValorInvalidoException.class, () -> service.finalizarPedido(comprador(0L), 9, itens));
        assertThrows(ValorInvalidoException.class, () -> service.finalizarPedido(comprador, 0, itens));
        assertThrows(ValorInvalidoException.class, () -> service.finalizarPedido(comprador, 9, null));
        assertThrows(ValorInvalidoException.class, () -> service.finalizarPedido(comprador, 9, List.of()));
    }

    @Test
    void finalizarPedidoConverteSQLException() {
        dao.falharEm = "finalizar";
        RuntimeException erro = assertThrows(RuntimeException.class,
                () -> service.finalizarPedido(comprador(1L), 2, List.of(3L)));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarPorIdRetornaPedidoOuInformaAusenciaEValidaId() {
        Pedido pedido = pedido(comprador(1L), 4);
        dao.pedidoEncontrado = pedido;
        assertSame(pedido, service.buscarPorId(5));
        assertEquals(5L, dao.idConsultado);

        dao.pedidoEncontrado = null;
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(5));
        assertThrows(ValorInvalidoException.class, () -> service.buscarPorId(0));

        dao.falharEm = "buscar";
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.buscarPorId(5));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void listarPorCompradorValidaIdEDelega() {
        List<Pedido> pedidos = List.of(new Pedido());
        dao.pedidos = pedidos;

        assertSame(pedidos, service.listarPorComprador(8));
        assertEquals(8L, dao.compradorIdConsultado);
        assertThrows(ValorInvalidoException.class, () -> service.listarPorComprador(0));

        dao.falharEm = "listar";
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.listarPorComprador(8));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void atualizarStatusValidaDadosEDelega() {
        service.atualizarStatus(1, 2, "pronto");
        assertEquals(1L, dao.pedidoId);
        assertEquals(2L, dao.lojaId);
        assertEquals("pronto", dao.status);
        assertThrows(ValorInvalidoException.class, () -> service.atualizarStatus(0, 2, "pronto"));
        assertThrows(ValorInvalidoException.class, () -> service.atualizarStatus(1, 0, "pronto"));
        assertThrows(ValorInvalidoException.class, () -> service.atualizarStatus(1, 2, null));

        dao.falharEm = "status";
        RuntimeException erro = assertThrows(RuntimeException.class,
                () -> service.atualizarStatus(1, 2, "pronto"));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void confirmarRecebimentoValidaEDelega() {
        Comprador comprador = comprador(8L);
        service.confirmarRecebimento(3, comprador);
        assertEquals(3L, dao.pedidoId);
        assertEquals(8L, dao.compradorId);
        assertThrows(ValorInvalidoException.class, () -> service.confirmarRecebimento(0, comprador));
        assertThrows(ValorInvalidoException.class, () -> service.confirmarRecebimento(3, null));
        assertThrows(ValorInvalidoException.class, () -> service.confirmarRecebimento(3, comprador(null)));

        dao.falharEm = "confirmar";
        RuntimeException erro = assertThrows(RuntimeException.class,
                () -> service.confirmarRecebimento(3, comprador));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void cancelarValidaEDelega() {
        Comprador comprador = comprador(8L);
        service.cancelar(3, comprador);
        assertEquals(3L, dao.pedidoId);
        assertEquals(8L, dao.compradorId);
        assertThrows(ValorInvalidoException.class, () -> service.cancelar(0, comprador));
        assertThrows(ValorInvalidoException.class, () -> service.cancelar(3, null));
        assertThrows(ValorInvalidoException.class, () -> service.cancelar(3, comprador(null)));

        dao.falharEm = "cancelar";
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.cancelar(3, comprador));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void removerValidaIdEDelega() {
        service.remover(6);
        assertEquals(6L, dao.idRemovido);
        assertThrows(ValorInvalidoException.class, () -> service.remover(0));

        dao.falharEm = "remover";
        RuntimeException erro = assertThrows(RuntimeException.class, () -> service.remover(6));
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    private Comprador comprador(Long id) {
        Comprador comprador = new Comprador();
        comprador.setId(id);
        return comprador;
    }

    private Pedido pedido(org.bcc.bloom.model.Usuario usuario, double valorTotal) {
        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setValorTotal(valorTotal);
        return pedido;
    }

    private static class FakePedidoDAO implements PedidoDAO {
        private String falharEm;
        private long idCriado = 10L;
        private long compradorId;
        private long carrinhoId;
        private double valorTotal;
        private List<Long> itemIds;
        private Pedido pedidoEncontrado;
        private List<Pedido> pedidos = List.of();
        private long idConsultado;
        private long compradorIdConsultado;
        private long pedidoId;
        private long lojaId;
        private String status;
        private long idRemovido;

        @Override
        public long criar(long compradorId, double valorTotal) throws SQLException {
            verificarFalha("criar");
            this.compradorId = compradorId;
            this.valorTotal = valorTotal;
            return idCriado;
        }

        @Override
        public long finalizarPedido(long compradorId, long carrinhoId, List<Long> itemIds) throws SQLException {
            verificarFalha("finalizar");
            this.compradorId = compradorId;
            this.carrinhoId = carrinhoId;
            this.itemIds = itemIds;
            return idCriado;
        }

        @Override
        public Pedido buscarPorId(long pedidoId) throws SQLException {
            verificarFalha("buscar");
            idConsultado = pedidoId;
            return pedidoEncontrado;
        }

        @Override
        public List<Pedido> listarPorComprador(long compradorId) throws SQLException {
            verificarFalha("listar");
            compradorIdConsultado = compradorId;
            return pedidos;
        }

        @Override
        public void atualizarStatus(long pedidoId, long lojaId, String status) throws SQLException {
            verificarFalha("status");
            this.pedidoId = pedidoId;
            this.lojaId = lojaId;
            this.status = status;
        }

        @Override
        public void confirmarRecebimento(long pedidoId, long compradorId) throws SQLException {
            verificarFalha("confirmar");
            this.pedidoId = pedidoId;
            this.compradorId = compradorId;
        }

        @Override
        public void cancelar(long pedidoId, long compradorId) throws SQLException {
            verificarFalha("cancelar");
            this.pedidoId = pedidoId;
            this.compradorId = compradorId;
        }

        @Override
        public void remover(long pedidoId) throws SQLException {
            verificarFalha("remover");
            idRemovido = pedidoId;
        }

        private void verificarFalha(String operacao) throws SQLException {
            if (operacao.equals(falharEm)) throw new SQLException("Falha simulada");
        }
    }
}
