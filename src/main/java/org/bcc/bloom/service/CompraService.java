package org.bcc.bloom.service;

import org.bcc.bloom.dao.CompraDAO;
import org.bcc.bloom.dao.DAOFactory;
import org.bcc.bloom.exception.ErroBancoDadosException;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;
import org.bcc.bloom.model.Produto;
import org.bcc.bloom.model.Vendedor;

import java.sql.SQLException;

public class CompraService {

    private final CompraDAO compraDAO;

    public CompraService() {
        this(DAOFactory.getCompraDAO());
    }

    public CompraService(CompraDAO compraDAO) {
        if (compraDAO == null) {
            throw new IllegalArgumentException(
                    "O DAO da compra não pode ser nulo."
            );
        }

        this.compraDAO = compraDAO;
    }

    public void realizarCompra(
            Comprador comprador,
            Produto produto,
            Vendedor vendedorDono,
            int quantidade
    ) {

        if (comprador == null || produto == null || vendedorDono == null) {
            throw new RecursoNaoEncontradoException(
                    "Comprador, produto ou vendedor não encontrado."
            );
        }

        if (comprador.getId() == null || comprador.getId() <= 0
                || produto.getId() == null || produto.getId() <= 0
                || vendedorDono.getId() == null || vendedorDono.getId() <= 0) {
            throw new ValorInvalidoException(
                    "Os IDs do comprador, produto e vendedor são obrigatórios."
            );
        }

        if (quantidade <= 0) {
            throw new ValorInvalidoException(
                    "A quantidade deve ser maior que zero."
            );
        }

        try {

            compraDAO.realizarCompra(
                    comprador.getId(),
                    produto.getId(),
                    vendedorDono.getId(),
                    quantidade
            );

        } catch (SQLException e) {
            throw new ErroBancoDadosException(
                    "Não foi possível realizar a compra: " + e.getMessage()
            );
        }
    }
}