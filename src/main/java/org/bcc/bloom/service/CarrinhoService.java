
package org.bcc.bloom.service;

import org.bcc.bloom.dao.CarrinhoDAO;
import org.bcc.bloom.dao.DAOFactory;
import org.bcc.bloom.dto.CarrinhoDTO;
import org.bcc.bloom.exception.CampoObrigatorioException;
import org.bcc.bloom.exception.ErroBancoDadosException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;

import java.sql.SQLException;
import java.util.Optional;

public class CarrinhoService {

    private final CarrinhoDAO carrinhoDAO;

    public CarrinhoService() {
        this(DAOFactory.getCarrinhoDAO());
    }

    public CarrinhoService(CarrinhoDAO carrinhoDAO) {
        if (carrinhoDAO == null) {
            throw new IllegalArgumentException(
                    "O DAO do carrinho não pode ser nulo."
            );
        }

        this.carrinhoDAO = carrinhoDAO;
    }

    public Long criar(long compradorId) {
        validarId(compradorId, "comprador");
        try {
            return carrinhoDAO.criarCarrinho(compradorId);
        } catch (SQLException e) {
            throw new ErroBancoDadosException("Erro ao criar carrinho.", e);
        }
    }

    public Long buscarPorId(long id) {
        validarId(id, "carrinho");
        try {
            return carrinhoDAO.buscarPorId(id);
        } catch (SQLException e) {
            throw new ErroBancoDadosException("Erro ao buscar carrinho.", e);
        }
    }

    public Long buscarPorComprador(long compradorId) {
        validarId(compradorId, "comprador");
        try {
            return carrinhoDAO.buscarPorComprador(compradorId);
        } catch (SQLException e) {
            throw new ErroBancoDadosException(
                    "Erro ao buscar carrinho do comprador.", e
            );
        }
    }

    public Long buscarOuCriarParaComprador(Comprador comprador) {
        if (comprador == null) {
            throw new CampoObrigatorioException(
                    "O comprador é obrigatório para buscar ou criar um carrinho."
            );
        }
        if (comprador.getId() == null || comprador.getId() <= 0) {
            throw new ValorInvalidoException(
                    "O comprador precisa ter um ID válido para possuir um carrinho."
            );
        }

        Long carrinhoId = comprador.getCarrinho_id();
        if (carrinhoId != null && buscarPorId(carrinhoId) != null) {
            return carrinhoId;
        }

        carrinhoId = buscarPorComprador(comprador.getId());
        if (carrinhoId == null) {
            carrinhoId = criar(comprador.getId());
        }

        comprador.SetCarrinho_id(carrinhoId);
        return carrinhoId;
    }

    public void remover(long carrinhoId) {
        validarId(carrinhoId, "carrinho");
        try {
            carrinhoDAO.excluirCarrinho(carrinhoId);
        } catch (SQLException e) {
            throw new ErroBancoDadosException("Erro ao remover carrinho.", e);
        }
    }

    public Optional<CarrinhoDTO> buscarItens(Long carrinhoId) {
        if (carrinhoId == null) {
            throw new CampoObrigatorioException(
                    "O ID do carrinho é obrigatório."
            );
        }
        validarId(carrinhoId, "carrinho");
        CarrinhoDTO carrinhoInfo;
        try {
            carrinhoInfo = carrinhoDAO.buscarItens(carrinhoId);
        } catch (SQLException e) {
            throw new ErroBancoDadosException(
                    "Erro ao buscar itens do carrinho.", e
            );
        }
        return Optional.ofNullable(carrinhoInfo);
    }

    private void validarId(long id, String recurso) {
        if (id <= 0) {
            throw new ValorInvalidoException(
                    "O ID do " + recurso + " deve ser maior que zero."
            );
        }
    }
}
