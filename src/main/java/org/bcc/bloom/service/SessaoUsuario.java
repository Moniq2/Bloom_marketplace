package org.bcc.bloom.service;

import org.bcc.bloom.model.Usuario;

public final class SessaoUsuario {

    private static final SessaoUsuario INSTANCIA = new SessaoUsuario();

    private volatile Usuario usuarioAtual;

    private SessaoUsuario() {
    }

    public static SessaoUsuario getInstancia() {
        return INSTANCIA;
    }

    public Usuario getUsuarioAtual() {
        return usuarioAtual;
    }

    public void iniciar(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("O usuário da sessão não pode ser nulo.");
        }
        usuarioAtual = usuario;
    }

    public void encerrar() {
        usuarioAtual = null;
    }
}
