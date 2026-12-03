
package org.example.previcontrol.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "DOCUMENTO")
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nome;

    @Column(length = 255)
    private String descricao;

    @ManyToMany(mappedBy = "documentos", fetch = FetchType.LAZY)
    private Set<PedidoAposentadoria> pedidos = new HashSet<>();

    public Documento() {
    }

    public Documento(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Set<PedidoAposentadoria> getPedidos() {
        return pedidos;
    }

    @Override
    public String toString() {
        return nome;
    }
}
