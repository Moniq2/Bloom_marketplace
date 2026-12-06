
package org.bcc.bloom.service;

import org.bcc.bloom.dao.DAOFactory;
import org.bcc.bloom.dao.PedidoDAO;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Pedido;

import java.sql.SQLException;
import java.util.List;

public class PedidoService {

    private final PedidoDAO pedidoDAO;

    public PedidoService() {
        this(DAOFactory.getPedidoDAO());
    }

    public PedidoService(PedidoDAO pedidoDAO) {
        if (pedidoDAO == null) {
            throw new IllegalArgumentException(
                    "O DAO do pedido não pode ser nulo."
            );
        }

        this.pedidoDAO = pedidoDAO;
    }

    public Pedido criar(Pedido pedido) {

        if (pedido == null) {
            throw new RecursoNaoEncontradoException(
                    "O pedido informado é invãlido."
            );
        }

        if (!(pedido.getUsuario() instanceof Comprador comprador)) {
            throw new ValorInvalidoException(
                    "O pedido precisa estar associado a um comprador."
            );
        }

        if (comprador.getId() == null || comprador.getId() <= 0) {
            throw new ValorInvalidoException(
                    "O ID do comprador é obrigatório."
            );
        }

        if (!Double.isFinite(pedido.getValorTotal())
                || pedido.getValorTotal() < 0) {
            throw new ValorInvalidoException(
                    "O valor total do pedido é invãlido."
            );
        }

        try {
            long id = pedidoDAO.criar(
                    comprador.getId(),
                    pedido.getValorTotal()
            );

            pedido.setId(id);
            return pedido;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Não foi possível criar o pedido.",
                    e
            );
        }
    }

    public long finalizarPedido(Comprador comprador, long carrinhoId, List<Long> itemIds) {
        if (comprador == null || comprador.getId() == null || comprador.getId() <= 0
                || carrinhoId <= 0 || itemIds == null || itemIds.isEmpty()) {
            throw new ValorInvalidoException("Comprador ou carrinho inv\u00e1lido.");
        }
        try {
            return pedidoDAO.finalizarPedido(comprador.getId(), carrinhoId, itemIds);
        } catch (SQLException e) {
            throw new RuntimeException("N\u00e3o foi poss\u00edvel registrar o pedido: " + e.getMessage(), e);
        }
    }

    public Pedido buscarPorId(long id) {

        if (id <= 0) {
            throw new ValorInvalidoException(
                    "O ID do pedido deve ser maior que zero."
            );
        }

        try {
            Pedido pedido = pedidoDAO.buscarPorId(id);

            if (pedido == null) {
                throw new RecursoNaoEncontradoException(
                        "Pedido não encontrado."
                );
            }

            return pedido;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Não foi possível buscar o pedido.",
                    e
            );
        }
    }

    public List<Pedido> listarPorComprador(long compradorId) {

        if (compradorId <= 0) {
            throw new ValorInvalidoException(
                    "O ID do comprador é invãlido."
            );
        }

        try {
            return pedidoDAO.listarPorComprador(compradorId);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Não foi possível listar os pedidos.",
                    e
            );
        }
    }

    public void atualizarStatus(long pedidoId, long lojaId, String status) {
        if (pedidoId <= 0 || lojaId <= 0 || status == null) {
            throw new ValorInvalidoException("Pedido, loja e status são obrigatórios.");
        }
        try {
            pedidoDAO.atualizarStatus(pedidoId, lojaId, status);
        } catch (SQLException e) {
            throw new RuntimeException("Não foi possível atualizar o status: " + e.getMessage(), e);
        }
    }

    public void confirmarRecebimento(long pedidoId, Comprador comprador) {
        if (pedidoId <= 0 || comprador == null || comprador.getId() == null || comprador.getId() <= 0) {
            throw new ValorInvalidoException("Pedido e comprador são obrigatórios.");
        }
        try {
            pedidoDAO.confirmarRecebimento(pedidoId, comprador.getId());
        } catch (SQLException e) {
            throw new RuntimeException("Não foi possível confirmar o recebimento: " + e.getMessage(), e);
        }
    }

    public void cancelar(long pedidoId, Comprador comprador) {
        if (pedidoId <= 0 || comprador == null || comprador.getId() == null || comprador.getId() <= 0) {
            throw new ValorInvalidoException("Pedido e comprador são obrigatórios.");
        }
        try {
            pedidoDAO.cancelar(pedidoId, comprador.getId());
        } catch (SQLException e) {
            throw new RuntimeException("Não foi possível cancelar o pedido: " + e.getMessage(), e);
        }
    }

    public void remover(long id) {

        if (id <= 0) {
            throw new ValorInvalidoException(
                    "O ID do pedido deve ser maior que zero."
            );
        }

        try {
            pedidoDAO.remover(id);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Não foi possível remover o pedido.",
                    e
            );
        }
    }
}
