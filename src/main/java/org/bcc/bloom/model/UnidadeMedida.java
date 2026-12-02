package org.bcc.bloom.model;

import java.util.Locale;

public enum UnidadeMedida {
    KG("kg"),
    G("g"),
    UND("und"),
    MACO("maço");

    private final String valorBanco;

    UnidadeMedida(String valorBanco) {
        this.valorBanco = valorBanco;
    }

    public String getValorBanco() {
        return valorBanco;
    }

    public static UnidadeMedida fromBanco(String valor) {
        if (valor == null || valor.isBlank()) {
            return KG;
        }
        String normalizado = valor.trim();
        for (UnidadeMedida unidade : values()) {
            if (unidade.valorBanco.equalsIgnoreCase(normalizado)) {
                return unidade;
            }
        }
        return valueOf(normalizado.toUpperCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return valorBanco;
    }
}
