package org.example.previcontrol.model.enums;

public enum SituacaoPedido {
    EM_ANDAMENTO("Em Andamento"),
    PENDENTE_DOCS("Pendente Documentos"),
    CONCLUIDO("Concluído");

    private final String descricao;

    SituacaoPedido(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}