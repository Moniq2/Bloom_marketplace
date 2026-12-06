package org.bcc.bloom.dao;

import org.bcc.bloom.model.Pedido;
import java.sql.SQLException;
import java.util.List;

public interface PedidoDAO {

    long criar(long compradorId, double valorTotal) throws SQLException;

    long finalizarPedido(long compradorId, long carrinhoId, List<Long> itemIds) throws SQLException;

    Pedido buscarPorId(long pedidoId) throws SQLException;

    List<Pedido> listarPorComprador(long compradorId) throws SQLException;

    void atualizarStatus(long pedidoId, long lojaId, String status) throws SQLException;

    void confirmarRecebimento(long pedidoId, long compradorId) throws SQLException;

    void cancelar(long pedidoId, long compradorId) throws SQLException;

    void remover(long pedidoId) throws SQLException;
}
