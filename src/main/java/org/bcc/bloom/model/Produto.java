package org.bcc.bloom.model;

import javafx.scene.image.Image;

import java.io.ByteArrayInputStream;

public class Produto {
    private Long id;
    private String nome;
    private String descricao;
    private int estoque;
    private double precoPorMedida;
    private UnidadeMedida unidadeMedida = UnidadeMedida.KG;
    private Categoria categoria;
    private byte[] imagem;
    private String nomeLoja;

    public Produto() {}

    public Produto(String nome, String descricao, int estoque, double precoPorMedida,
                   UnidadeMedida unidadeMedida, Categoria categoria, byte[] imagem) {
        this.nome = nome;
        this.descricao = descricao;
        this.estoque = estoque;
        this.precoPorMedida = precoPorMedida;
        this.unidadeMedida = unidadeMedida;
        this.categoria = categoria;
        this.imagem = imagem;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public int getEstoque() { return estoque; }
    public void setEstoque(int estoque) { this.estoque = estoque; }

    public double getPrecoPorMedida() { return precoPorMedida; }
    public void setPrecoPorMedida(double precoPorMedida) { this.precoPorMedida = precoPorMedida; }

    public UnidadeMedida getUnidadeMedida() { return unidadeMedida; }
    public void setUnidadeMedida(UnidadeMedida unidadeMedida) { this.unidadeMedida = unidadeMedida; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public byte[] getImagemBytes() { return imagem; }

   
    public Image getImagem() {
        if (imagem == null || imagem.length == 0) {
            return null;
        }
        return new Image(new ByteArrayInputStream(imagem));
    }

    public void setImagem(byte[] imagem) { this.imagem = imagem; }

    public String getNomeLoja() { return nomeLoja; }
    public void setNomeLoja(String nomeLoja) { this.nomeLoja = nomeLoja; }
}
