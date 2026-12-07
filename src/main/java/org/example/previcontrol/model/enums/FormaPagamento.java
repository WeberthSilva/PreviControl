package org.example.previcontrol.model.enums;

public enum FormaPagamento {
    PIX("PIX"),
    TRANSFERENCIA("Transferência Bancária"),
    DINHEIRO("Dinheiro"),
    CARTAO("Cartão"),
    BOLETO("Boleto");

    private final String descricao;

    FormaPagamento(String descricao) {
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