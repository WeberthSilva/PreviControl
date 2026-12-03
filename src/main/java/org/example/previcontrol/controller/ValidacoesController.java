package org.example.previcontrol.controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

final class ValidacoesController {
    private ValidacoesController() {}
    static boolean cpfValido(String cpf) {
        String n = cpf.replaceAll("[^0-9]", "");
        if (n.length() != 11 || n.chars().distinct().count() == 1) return false;
        for (int pos = 9; pos <= 10; pos++) {
            int soma = 0;
            for (int i = 0; i < pos; i++) soma += (n.charAt(i) - '0') * (pos + 1 - i);
            int digito = 11 - soma % 11;
            if (digito >= 10) digito = 0;
            if (digito != n.charAt(pos) - '0') return false;
        }
        return true;
    }
    static boolean confirmar(String mensagem) {
        return new Alert(Alert.AlertType.CONFIRMATION, mensagem, ButtonType.YES, ButtonType.NO)
                .showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }
}
