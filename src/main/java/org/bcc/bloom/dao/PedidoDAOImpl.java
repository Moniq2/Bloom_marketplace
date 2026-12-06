
package org.bcc.bloom.dao;

import org.bcc.bloom.model.Categoria;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Pedido;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.model.UnidadeMedida;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PedidoDAOImpl implements PedidoDAO {

    private record ItemDoCarrinho(long itemId, long produtoId, int quantidade, BigDecimal valorUnitario) {}

    @Override
    public long finalizarPedido(long compradorId, long carrinhoId, List<Long> itemIds) throws SQLException {
        if (itemIds == null || itemIds.isEmpty() || itemIds.stream().anyMatch(id -> id == null || id <= 0)
                || itemIds.stream().distinct().count() != itemIds.size()) {
            throw new IllegalArgumentException("Selecione ao menos um item válido do carrinho.");
        }
        try (Connection conexao = DatabaseConnection.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                long saldoComprador;
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "SELECT saldo FROM comprador WHERE id = ? FOR UPDATE")) {
                    stmt.setLong(1, compradorId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Comprador não encontrado.");
                        saldoComprador = rs.getLong("saldo");
                    }
                }

                try (PreparedStatement stmt = conexao.prepareStatement(
                        "SELECT id FROM carrinho WHERE id = ? AND comprador_id = ? FOR UPDATE")) {
                    stmt.setLong(1, carrinhoId);
                    stmt.setLong(2, compradorId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Carrinho não encontrado para este comprador.");
                    }
                }

                String placeholders = String.join(",", java.util.Collections.nCopies(itemIds.size(), "?"));
                String sqlItens = "SELECT i.id, i.produto_id, i.quantidade, i.valor_unitario, p.estoque "
                        + "FROM item i JOIN produto p ON p.id = i.produto_id "
                        + "WHERE i.container_id = ? AND i.id IN (" + placeholders + ") "
                        + "ORDER BY p.id FOR UPDATE";
                List<ItemDoCarrinho> itens = new ArrayList<>();
                BigDecimal total = BigDecimal.ZERO;
                try (PreparedStatement stmt = conexao.prepareStatement(sqlItens)) {
                    stmt.setLong(1, carrinhoId);
                    for (int i = 0; i < itemIds.size(); i++) stmt.setLong(i + 2, itemIds.get(i));
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            int quantidade = rs.getInt("quantidade");
                            BigDecimal preco = rs.getBigDecimal("valor_unitario");
                            if (quantidade <= 0 || quantidade > rs.getInt("estoque")) {
                                throw new SQLException("Estoque insuficiente para um ou mais produtos.");
                            }
                            if (preco == null || preco.signum() < 0) throw new SQLException("Preço inválido em um item.");
                            itens.add(new ItemDoCarrinho(rs.getLong("id"), rs.getLong("produto_id"), quantidade, preco));
                            total = total.add(preco.multiply(BigDecimal.valueOf(quantidade)));
                        }
                    }
                }
                if (itens.size() != itemIds.size() || total.signum() <= 0) {
                    throw new SQLException("Um ou mais itens selecionados não pertencem a este carrinho.");
                }
                total = total.setScale(2, java.math.RoundingMode.HALF_UP);
                long totalCentavos = total.movePointRight(2).longValueExact();
                if (saldoComprador < totalCentavos) {
                    throw new SQLException("Saldo insuficiente. Adicione saldo para concluir o pedido.");
                }

                try (PreparedStatement stmt = conexao.prepareStatement(
                        "UPDATE comprador SET saldo = saldo - ? WHERE id = ? AND saldo >= ?")) {
                    stmt.setLong(1, totalCentavos);
                    stmt.setLong(2, compradorId);
                    stmt.setLong(3, totalCentavos);
                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("Saldo insuficiente. Adicione saldo para concluir o pedido.");
                    }
                }

                long pedidoId;
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "SELECT GREATEST(COALESCE((SELECT MAX(id) FROM carrinho), 0), "
                                + "COALESCE((SELECT MAX(id) FROM pedido), 0)) + 1 AS proximo_id");
                     ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Não foi possível reservar o ID do pedido.");
                    pedidoId = rs.getLong("proximo_id");
                }
                long novoCarrinhoId = Math.addExact(pedidoId, 1);
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "INSERT INTO pedido (id, comprador_id, valor_total, status, data) "
                                + "VALUES (?, ?, ?, 'preparando', CURRENT_DATE)")) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, compradorId);
                    stmt.setBigDecimal(3, total);
                    stmt.executeUpdate();
                }

                String moverSelecionados = "UPDATE item SET container_id = ? WHERE container_id = ? AND id IN ("
                        + placeholders + ")";
                try (PreparedStatement stmt = conexao.prepareStatement(moverSelecionados)) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, carrinhoId);
                    for (int i = 0; i < itemIds.size(); i++) stmt.setLong(i + 3, itemIds.get(i));
                    if (stmt.executeUpdate() != itemIds.size()) {
                        throw new SQLException("Os itens selecionados mudaram durante a finalização.");
                    }
                }

                try (PreparedStatement stmt = conexao.prepareStatement(
                        "UPDATE item SET container_id = ? WHERE container_id = ?")) {
                    stmt.setLong(1, novoCarrinhoId);
                    stmt.setLong(2, carrinhoId);
                    stmt.executeUpdate();
                }
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "DELETE FROM carrinho WHERE id = ? AND comprador_id = ?")) {
                    stmt.setLong(1, carrinhoId);
                    stmt.setLong(2, compradorId);
                    if (stmt.executeUpdate() != 1) throw new SQLException("Não foi possível atualizar o carrinho.");
                }
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "INSERT INTO carrinho (id, comprador_id) VALUES (?, ?)")) {
                    stmt.setLong(1, novoCarrinhoId);
                    stmt.setLong(2, compradorId);
                    stmt.executeUpdate();
                }
                conexao.commit();
                return pedidoId;
            } catch (SQLException | RuntimeException e) {
                try { conexao.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }

    @Override
    public long criar(long compradorId, double valorTotal)
            throws SQLException {

        if (compradorId <= 0 || !Double.isFinite(valorTotal)
                || valorTotal < 0) {
            throw new IllegalArgumentException("Dados do pedido inválidos.");
        }

        String sql = "INSERT INTO pedido (comprador_id, valor_total, data) VALUES (?, ?, CURRENT_DATE)";

        try (Connection conexao = DatabaseConnection.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setLong(1, compradorId);
            stmt.setBigDecimal(2, BigDecimal.valueOf(valorTotal));
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }

            throw new SQLException("Não foi possível obter o ID do pedido.");
        }
    }

    @Override
    public Pedido buscarPorId(long pedidoId) throws SQLException {

        String sql = "SELECT id, comprador_id, valor_total, status, data FROM pedido WHERE id = ?";

        try (Connection conexao = DatabaseConnection.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setLong(1, pedidoId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                long id = rs.getLong("id");
                long compradorId = rs.getLong("comprador_id");
                double valorTotal = rs.getBigDecimal("valor_total").doubleValue();
                String status = rs.getString("status");

                Comprador comprador = new Comprador();
                comprador.setId(compradorId);

                ArrayList<Produto> produtos = carregarProdutos(conexao, id);

                Pedido pedido = new Pedido(id, comprador, valorTotal, produtos);
                pedido.setStatus(status);
                java.sql.Date data = rs.getDate("data");
                pedido.setData(data == null ? null : data.toLocalDate());
                return pedido;
            }
        }
    }

    @Override
    public List<Pedido> listarPorComprador(long compradorId)
            throws SQLException {

        if (compradorId <= 0) {
            throw new IllegalArgumentException("ID do comprador inválido.");
        }

        List<Long> ids = new ArrayList<>();

        String sql = "SELECT id FROM pedido WHERE comprador_id = ? ORDER BY id DESC";

        try (Connection conexao = DatabaseConnection.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setLong(1, compradorId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("id"));
                }
            }
        }

        List<Pedido> pedidos = new ArrayList<>();

        for (Long id : ids) {
            Pedido pedido = buscarPorId(id);

            if (pedido != null) {
                pedidos.add(pedido);
            }
        }

        return pedidos;
    }

    @Override
    public void atualizarStatus(long pedidoId, long lojaId, String status) throws SQLException {
        if (!List.of("preparando", "pronto", "saiu para entrega", "entregue").contains(status)) {
            throw new IllegalArgumentException("Status de pedido inválido.");
        }
        try (Connection conexao = DatabaseConnection.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                String statusAtual;
                try (PreparedStatement stmt = conexao.prepareStatement("SELECT status FROM pedido WHERE id = ? FOR UPDATE")) {
                    stmt.setLong(1, pedidoId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Pedido não encontrado.");
                        statusAtual = rs.getString("status");
                    }
                }
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "SELECT 1 FROM item i JOIN produto p ON p.id = i.produto_id WHERE i.container_id = ? AND p.loja_id = ? LIMIT 1")) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, lojaId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Pedido não encontrado para esta loja.");
                    }
                }
                if (status.equals(statusAtual)) {
                    conexao.commit();
                    return;
                }
                int etapaAtual = etapaStatus(statusAtual);
                int novaEtapa = etapaStatus(status);
                if (etapaAtual < 0 || novaEtapa < etapaAtual) {
                    throw new SQLException("O status do pedido não pode voltar para uma etapa anterior.");
                }
                if (etapaAtual < 2 && novaEtapa >= 2) despacharPedido(conexao, pedidoId);
                try (PreparedStatement stmt = conexao.prepareStatement("UPDATE pedido SET status = ? WHERE id = ?")) {
                    stmt.setString(1, status);
                    stmt.setLong(2, pedidoId);
                    stmt.executeUpdate();
                }
                conexao.commit();
            } catch (SQLException | RuntimeException e) {
                try { conexao.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }

    private int etapaStatus(String status) {
        switch (status) {
            case "preparando": return 0;
            case "pronto": return 1;
            case "saiu para entrega": return 2;
            case "entregue": return 3;
            case "recebido": return 4;
            default: return -1;
        }
    }

    private void despacharPedido(Connection conexao, long pedidoId) throws SQLException {
        record ItemDespacho(long produtoId, int quantidade) {}
        List<ItemDespacho> itens = new ArrayList<>();
        String sql = "SELECT produto_id, quantidade FROM item WHERE container_id = ? ORDER BY produto_id FOR UPDATE";
        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setLong(1, pedidoId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int quantidade = rs.getInt("quantidade");
                    if (quantidade <= 0) throw new SQLException("Quantidade invãlida no pedido.");
                    itens.add(new ItemDespacho(rs.getLong("produto_id"), quantidade));
                }
            }
        }
        if (itens.isEmpty()) throw new SQLException("Este pedido não possui itens.");
        for (ItemDespacho item : itens) {
            try (PreparedStatement stmt = conexao.prepareStatement(
                    "UPDATE produto SET estoque = estoque - ? WHERE id = ? AND estoque >= ?")) {
                stmt.setInt(1, item.quantidade());
                stmt.setLong(2, item.produtoId());
                stmt.setInt(3, item.quantidade());
                if (stmt.executeUpdate() != 1) throw new SQLException("Estoque insuficiente para enviar o pedido.");
            }
        }
    }

    @Override
    public void confirmarRecebimento(long pedidoId, long compradorId) throws SQLException {
        try (Connection conexao = DatabaseConnection.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                String status;
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "SELECT status FROM pedido WHERE id = ? AND comprador_id = ? FOR UPDATE")) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, compradorId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Pedido não encontrado para este comprador.");
                        status = rs.getString("status");
                    }
                }
                if (!"entregue".equals(status)) {
                    throw new SQLException("Só é possível confirmar o recebimento de um pedido marcado como entregue.");
                }

                creditarVendedores(conexao, pedidoId);
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "UPDATE pedido SET status = 'recebido' WHERE id = ? AND comprador_id = ? "
                                + "AND status = 'entregue'")) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, compradorId);
                    if (stmt.executeUpdate() != 1) throw new SQLException("O pedido mudou de status durante a confirmação.");
                }
                conexao.commit();
            } catch (SQLException | RuntimeException e) {
                try { conexao.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }

    private void creditarVendedores(Connection conexao, long pedidoId) throws SQLException {
        List<Long> vendedorIds = new ArrayList<>();
        List<Long> creditos = new ArrayList<>();
        String sql = "SELECT i.quantidade, i.valor_unitario, "
                + "(SELECT v.id FROM vendedor v WHERE v.loja_id = p.loja_id ORDER BY v.id LIMIT 1) AS vendedor_id "
                + "FROM item i JOIN produto p ON p.id = i.produto_id "
                + "WHERE i.container_id = ? ORDER BY p.id FOR UPDATE";
        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setLong(1, pedidoId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int quantidade = rs.getInt("quantidade");
                    BigDecimal valorUnitario = rs.getBigDecimal("valor_unitario");
                    long vendedorId = rs.getLong("vendedor_id");
                    boolean vendedorAusente = rs.wasNull();
                    if (quantidade <= 0 || valorUnitario == null || valorUnitario.signum() < 0 || vendedorAusente) {
                        throw new SQLException("Item do pedido ou vendedor invãlido.");
                    }
                    long valorCentavos = valorUnitario.multiply(BigDecimal.valueOf(quantidade))
                            .setScale(2, java.math.RoundingMode.HALF_UP).movePointRight(2).longValueExact();
                    int indice = -1;
                    for (int i = 0; i < vendedorIds.size(); i++) {
                        if (vendedorIds.get(i) == vendedorId) {
                            indice = i;
                            break;
                        }
                    }
                    if (indice == -1) {
                        vendedorIds.add(vendedorId);
                        creditos.add(valorCentavos);
                    } else {
                        creditos.set(indice, Math.addExact(creditos.get(indice), valorCentavos));
                    }
                }
            }
        }
        if (vendedorIds.isEmpty()) throw new SQLException("Nenhum vendedor foi encontrado para este pedido.");
        try (PreparedStatement stmt = conexao.prepareStatement(
                "UPDATE vendedor SET saldo = saldo + ? WHERE id = ?")) {
            for (int i = 0; i < vendedorIds.size(); i++) {
                stmt.setLong(1, creditos.get(i));
                stmt.setLong(2, vendedorIds.get(i));
                if (stmt.executeUpdate() != 1) throw new SQLException("Não foi possível creditar o vendedor.");
            }
        }
    }

    @Override
    public void cancelar(long pedidoId, long compradorId) throws SQLException {
        try (Connection conexao = DatabaseConnection.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                BigDecimal total;
                String status;
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "SELECT valor_total, status FROM pedido WHERE id = ? AND comprador_id = ? FOR UPDATE")) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, compradorId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Pedido não encontrado.");
                        total = rs.getBigDecimal("valor_total");
                        status = rs.getString("status");
                    }
                }
                if (!List.of("preparando", "pronto").contains(status)) {
                    throw new SQLException("O pedido não pode mais ser cancelado. Ele pode já ter sido enviado.");
                }
                if (total == null || total.signum() <= 0) {
                    throw new SQLException("O valor do pedido é inválido para reembolso.");
                }
                long reembolsoCentavos = total.setScale(2, java.math.RoundingMode.HALF_UP)
                        .movePointRight(2).longValueExact();
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "UPDATE comprador SET saldo = saldo + ? WHERE id = ?")) {
                    stmt.setLong(1, reembolsoCentavos);
                    stmt.setLong(2, compradorId);
                    if (stmt.executeUpdate() != 1) throw new SQLException("Não foi possível devolver o saldo ao comprador.");
                }
                try (PreparedStatement stmt = conexao.prepareStatement(
                        "UPDATE pedido SET status = 'cancelado' WHERE id = ? AND comprador_id = ? "
                                + "AND status IN ('preparando', 'pronto')")) {
                    stmt.setLong(1, pedidoId);
                    stmt.setLong(2, compradorId);
                    if (stmt.executeUpdate() != 1) throw new SQLException("O pedido mudou de status durante o cancelamento.");
                }
                conexao.commit();
            } catch (SQLException | RuntimeException e) {
                try { conexao.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }

    @Override
    public void remover(long pedidoId) throws SQLException {

        if (pedidoId <= 0) {
            throw new IllegalArgumentException("ID do pedido inválido.");
        }

        try (Connection conexao = DatabaseConnection.getConnection()) {

            conexao.setAutoCommit(false);

            try {
                String excluirItens = "DELETE FROM item WHERE container_id = ?";

                try (PreparedStatement stmt = conexao.prepareStatement(excluirItens)) {
                    stmt.setLong(1, pedidoId);
                    stmt.executeUpdate();
                }

                String excluirPedido = "DELETE FROM pedido WHERE id = ?";

                try (PreparedStatement stmt = conexao.prepareStatement(excluirPedido)) {
                    stmt.setLong(1, pedidoId);

                    if (stmt.executeUpdate() == 0) {
                        throw new SQLException("Pedido não encontrado.");
                    }
                }

                conexao.commit();

            } catch (SQLException | RuntimeException e) {
                try {
                    conexao.rollback();
                } catch (SQLException erroRollback) {
                    e.addSuppressed(erroRollback);
                }

                throw e;
            }
        }
    }

    private ArrayList<Produto> carregarProdutos(
            Connection conexao,
            long pedidoId
    ) throws SQLException {

        ArrayList<Produto> produtos = new ArrayList<>();

        String sql = "SELECT p.id, p.nome, p.descricao, p.estoque, i.quantidade, i.valor_unitario, "
                + "p.preco_por_medida, p.unidade_medida, p.categoria, p.imagem "
                + "FROM item i "
                + "INNER JOIN produto p ON p.id = i.produto_id "
                + "WHERE i.container_id = ? "
                + "ORDER BY i.id";

        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setLong(1, pedidoId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    int quantidade = rs.getInt("quantidade");
                    if (quantidade <= 0) throw new SQLException("A quantidade do item do pedido é inválida.");
                    Produto produto = new Produto();

                    produto.setId(rs.getLong("id"));
                    produto.setNome(rs.getString("nome"));
                    produto.setDescricao(rs.getString("descricao"));
                    produto.setEstoque(rs.getInt("estoque"));
                    produto.setPrecoPorMedida(rs.getDouble("valor_unitario"));
                    produto.setUnidadeMedida(UnidadeMedida.fromBanco(rs.getString("unidade_medida")));
                    produto.setImagem(rs.getBytes("imagem"));

                    String categoriaBanco = rs.getString("categoria");

                    if (categoriaBanco != null) {
                        if ("grãos".equalsIgnoreCase(categoriaBanco)) {
                            produto.setCategoria(Categoria.GRAOS);
                        } else {
                            produto.setCategoria(
                                    Categoria.valueOf(
                                            categoriaBanco.toUpperCase()
                                    )
                            );
                        }
                    }

                    for (int i = 0; i < quantidade; i++) {
                        produtos.add(produto);
                    }
                }
            }
        }

        return produtos;
    }
}
