package org.bcc.bloom.service;

import org.bcc.bloom.dao.CarrinhoDAO;
import org.bcc.bloom.dto.CarrinhoDTO;
import org.bcc.bloom.exception.CampoObrigatorioException;
import org.bcc.bloom.exception.ErroBancoDadosException;
import org.bcc.bloom.exception.RecursoNaoEncontradoException;
import org.bcc.bloom.exception.ValorInvalidoException;
import org.bcc.bloom.model.Comprador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CarrinhoServiceTest {

    private FakeCarrinhoDAO dao;
    private CarrinhoService service;

    @BeforeEach
    void setUp() {
        dao = new FakeCarrinhoDAO();
        service = new CarrinhoService(dao);
    }

    @Test
    void construtorRejeitaDaoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new CarrinhoService(null));
    }

    @Test
    void criarDelegaAoDaoERetornaId() {
        dao.idCriado = 31L;

        assertEquals(31L, service.criar(7));
        assertEquals(7L, dao.compradorIdCriacao);
    }

    @Test
    void criarRejeitaIdDeCompradorInvalido() {
        assertThrows(ValorInvalidoException.class, () -> service.criar(0));
        assertEquals(0, dao.criacoes);
    }

    @Test
    void criarConverteSQLExceptionEmErroBancoDados() {
        dao.falharEm = "criar";

        ErroBancoDadosException erro = assertThrows(
                ErroBancoDadosException.class,
                () -> service.criar(7)
        );

        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarPorIdRetornaIdQuandoEncontrado() {
        dao.idEncontrado = 12L;

        assertEquals(12L, service.buscarPorId(12));
        assertEquals(12L, dao.idConsultado);
    }

    @Test
    void buscarPorIdRetornaNuloQuandoNaoEncontrado() {
        assertNull(service.buscarPorId(12));
    }

    @Test
    void buscarPorIdRejeitaIdInvalidoEConverteErroSql() {
        assertThrows(ValorInvalidoException.class, () -> service.buscarPorId(-1));

        dao.falharEm = "buscarPorId";
        ErroBancoDadosException erro = assertThrows(
                ErroBancoDadosException.class,
                () -> service.buscarPorId(12)
        );
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarPorCompradorDelegaAoDao() {
        dao.carrinhoDoComprador = 18L;

        assertEquals(18L, service.buscarPorComprador(7));
        assertEquals(7L, dao.compradorIdConsultado);
    }

    @Test
    void buscarPorCompradorRejeitaIdInvalidoEConverteErroSql() {
        assertThrows(ValorInvalidoException.class, () -> service.buscarPorComprador(0));

        dao.falharEm = "buscarPorComprador";
        ErroBancoDadosException erro = assertThrows(
                ErroBancoDadosException.class,
                () -> service.buscarPorComprador(7)
        );
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarOuCriarReutilizaCarrinhoAssociadoExistente() {
        Comprador comprador = comprador(7L, 22L);
        dao.idEncontrado = 22L;

        assertEquals(22L, service.buscarOuCriarParaComprador(comprador));
        assertEquals(0, dao.buscasPorComprador);
        assertEquals(0, dao.criacoes);
    }

    @Test
    void buscarOuCriarUsaCarrinhoJaExistenteDoComprador() {
        Comprador comprador = comprador(7L, 10L);
        dao.idEncontrado = null;
        dao.carrinhoDoComprador = 25L;

        assertEquals(25L, service.buscarOuCriarParaComprador(comprador));
        assertEquals(25L, comprador.getCarrinho_id());
        assertEquals(1, dao.buscasPorComprador);
        assertEquals(0, dao.criacoes);
    }

    @Test
    void buscarOuCriarCriaCarrinhoQuandoNaoExiste() {
        Comprador comprador = comprador(7L, null);
        dao.idEncontrado = null;
        dao.carrinhoDoComprador = null;
        dao.idCriado = 40L;

        assertEquals(40L, service.buscarOuCriarParaComprador(comprador));
        assertEquals(40L, comprador.getCarrinho_id());
        assertEquals(1, dao.criacoes);
        assertEquals(7L, dao.compradorIdCriacao);
    }

    @Test
    void buscarOuCriarValidaComprador() {
        assertThrows(
                CampoObrigatorioException.class,
                () -> service.buscarOuCriarParaComprador(null)
        );
        assertThrows(
                ValorInvalidoException.class,
                () -> service.buscarOuCriarParaComprador(comprador(null, null))
        );
        assertThrows(
                ValorInvalidoException.class,
                () -> service.buscarOuCriarParaComprador(comprador(0L, null))
        );
        assertEquals(0, dao.buscasPorId + dao.buscasPorComprador + dao.criacoes);
    }

    @Test
    void removerDelegaAoDao() {
        service.remover(15);

        assertEquals(15L, dao.idRemovido);
    }

    @Test
    void removerValidaIdEConverteErroSql() {
        assertThrows(ValorInvalidoException.class, () -> service.remover(0));

        dao.falharEm = "remover";
        ErroBancoDadosException erro = assertThrows(
                ErroBancoDadosException.class,
                () -> service.remover(15)
        );
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarItensRetornaCarrinhoQuandoDaoEncontra() {
        CarrinhoDTO carrinho = new CarrinhoDTO(List.of(), List.of());
        dao.carrinhoItens = carrinho;

        assertEquals(Optional.of(carrinho), service.buscarItens(9L));
        assertEquals(9L, dao.idConsultado);
    }

    @Test
    void buscarItensRetornaOptionalVazioQuandoDaoRetornaNulo() {
        assertTrue(service.buscarItens(9L).isEmpty());
    }

    @Test
    void buscarItensValidaIdEConverteErroSql() {
        assertThrows(
                CampoObrigatorioException.class,
                () -> service.buscarItens(null)
        );
        assertThrows(
                ValorInvalidoException.class,
                () -> service.buscarItens(0L)
        );

        dao.falharEm = "buscarItens";
        ErroBancoDadosException erro = assertThrows(
                ErroBancoDadosException.class,
                () -> service.buscarItens(9L)
        );
        assertInstanceOf(SQLException.class, erro.getCause());
    }

    @Test
    void buscarItensPreservaExcecaoDeRecursoNaoEncontrado() {
        RecursoNaoEncontradoException esperado =
                new RecursoNaoEncontradoException("Carrinho não encontrado.");
        dao.excecaoAoBuscarItens = esperado;

        RecursoNaoEncontradoException obtido = assertThrows(
                RecursoNaoEncontradoException.class,
                () -> service.buscarItens(9L)
        );

        assertSame(esperado, obtido);
    }

    private Comprador comprador(Long id, Long carrinhoId) {
        Comprador comprador = new Comprador();
        comprador.setId(id);
        comprador.SetCarrinho_id(carrinhoId);
        return comprador;
    }

    private static class FakeCarrinhoDAO implements CarrinhoDAO {
        private Long idCriado = 50L;
        private Long idEncontrado;
        private Long carrinhoDoComprador;
        private Long compradorIdCriacao;
        private Long compradorIdConsultado;
        private Long idConsultado;
        private Long idRemovido;
        private int criacoes;
        private int buscasPorId;
        private int buscasPorComprador;
        private String falharEm;
        private CarrinhoDTO carrinhoItens;
        private RuntimeException excecaoAoBuscarItens;

        @Override
        public long criarCarrinho(long compradorId) throws SQLException {
            verificarFalha("criar");
            criacoes++;
            compradorIdCriacao = compradorId;
            return idCriado;
        }

        @Override
        public Long buscarPorId(long id) throws SQLException {
            verificarFalha("buscarPorId");
            buscasPorId++;
            idConsultado = id;
            return idEncontrado;
        }

        @Override
        public Long buscarPorComprador(long compradorId) throws SQLException {
            verificarFalha("buscarPorComprador");
            buscasPorComprador++;
            compradorIdConsultado = compradorId;
            return carrinhoDoComprador;
        }

        @Override
        public CarrinhoDTO buscarItens(Long carrinhoId) throws SQLException {
            verificarFalha("buscarItens");
            idConsultado = carrinhoId;
            if (excecaoAoBuscarItens != null) {
                throw excecaoAoBuscarItens;
            }
            return carrinhoItens;
        }

        @Override
        public void excluirCarrinho(long carrinhoId) throws SQLException {
            verificarFalha("remover");
            idRemovido = carrinhoId;
        }

        private void verificarFalha(String operacao) throws SQLException {
            if (operacao.equals(falharEm)) {
                throw new SQLException("Falha simulada em " + operacao);
            }
        }
    }
}
