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

    public boolean isFinal() {
        return this == CONCLUIDO;
    }

    public static SituacaoPedido fromDescricao(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        for (SituacaoPedido s : values()) {
            if (s.name().equalsIgnoreCase(texto.trim()) || s.descricao.equalsIgnoreCase(texto.trim())) {
                return s;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return descricao;
    }
}