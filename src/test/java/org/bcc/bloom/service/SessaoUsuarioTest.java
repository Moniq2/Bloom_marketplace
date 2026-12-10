package org.bcc.bloom.service;

import org.bcc.bloom.model.Comprador;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessaoUsuarioTest {
    private final SessaoUsuario sessao = SessaoUsuario.getInstancia();

    @AfterEach
    void limparSessao() {
        sessao.encerrar();
    }

    @Test
    void sempreRetornaMesmaInstancia() {
        assertSame(sessao, SessaoUsuario.getInstancia());
    }

    @Test
    void iniciarArmazenaUsuarioAtual() {
        Comprador comprador = new Comprador();

        sessao.iniciar(comprador);

        assertSame(comprador, sessao.getUsuarioAtual());
    }

    @Test
    void iniciarRejeitaUsuarioNulo() {
        assertThrows(IllegalArgumentException.class, () -> sessao.iniciar(null));
        assertNull(sessao.getUsuarioAtual());
    }

    @Test
    void encerrarRemoveUsuarioAtual() {
        sessao.iniciar(new Comprador());

        sessao.encerrar();

        assertNull(sessao.getUsuarioAtual());
    }
}
