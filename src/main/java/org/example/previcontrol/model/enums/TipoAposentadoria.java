package org.example.previcontrol.model.enums;

public enum TipoAposentadoria {
    IDADE("Por Idade"),
    TEMPO_CONTRIBUICAO("Por Tempo de Contribuição"),
    ESPECIAL("Especial"),
    BPC("BPC / LOAS"),
    OUTRO("Outro");

    private final String descricao;

    TipoAposentadoria(String descricao) {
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