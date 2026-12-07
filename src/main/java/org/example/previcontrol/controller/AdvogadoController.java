package org.example.previcontrol.controller;

import java.util.List;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import org.example.previcontrol.dao.AdvogadoDAO;
import org.example.previcontrol.model.Advogado;

public class AdvogadoController {

    private final AdvogadoDAO advogadoDAO = new AdvogadoDAO();
    private Advogado perfilAdvogado;

    private Consumer<String> statusCallback;
    private Runnable onAlteradoCallback;

    @FXML private TextField txtAdvogadoNome;
    @FXML private TextField txtAdvogadoCpf;
    @FXML private TextField txtAdvogadoTelefone;
    @FXML private TextField txtAdvogadoOab;

    @FXML
    public void initialize() {
        carregarPerfil();
    }

    public void configurar(Consumer<String> statusCallback, Runnable onAlteradoCallback) {
        this.statusCallback = statusCallback;
        this.onAlteradoCallback = onAlteradoCallback;
    }

    public List<Advogado> listarTodos() {
        return advogadoDAO.listarTodos();
    }

    public Advogado obterPerfilUnico() {
        if (perfilAdvogado == null) {
            perfilAdvogado = advogadoDAO.buscarOuCriarPerfilUnico();
        }
        return perfilAdvogado;
    }

    private void carregarPerfil() {
        perfilAdvogado = advogadoDAO.buscarOuCriarPerfilUnico();
        txtAdvogadoNome.setText(nvl(perfilAdvogado.getNome()));
        txtAdvogadoCpf.setText(nvl(perfilAdvogado.getCpf()));
        txtAdvogadoTelefone.setText(nvl(perfilAdvogado.getTelefone()));
        txtAdvogadoOab.setText(nvl(perfilAdvogado.getOab()));
    }

    @FXML
    private void salvarAdvogado() {
        try {
            String nome = txtAdvogadoNome.getText() == null ? "" : txtAdvogadoNome.getText().trim();
            String cpfBruto = txtAdvogadoCpf.getText() == null ? "" : txtAdvogadoCpf.getText().trim();
            String telefone = txtAdvogadoTelefone.getText() == null ? "" : txtAdvogadoTelefone.getText().trim();
            String oab = txtAdvogadoOab.getText() == null ? "" : txtAdvogadoOab.getText().trim().toUpperCase();

            if (nome.isEmpty() || cpfBruto.isEmpty() || oab.isEmpty()) {
                alertaAviso("Preencha Nome, CPF e OAB do advogado.");
                return;
            }

            if (!cpfBruto.matches("[0-9.\\- ]+")) {
                alertaAviso("CPF inválido. Confira os 11 dígitos.");
                return;
            }

            String cpf = cpfBruto.replaceAll("\\D", "");
            if (!ValidacoesController.cpfValido(cpf)) {
                alertaAviso("CPF inválido. Confira os 11 dígitos.");
                return;
            }

            if (perfilAdvogado == null) {
                perfilAdvogado = advogadoDAO.buscarOuCriarPerfilUnico();
            }

            perfilAdvogado.setNome(nome);
            perfilAdvogado.setCpf(cpf);
            perfilAdvogado.setTelefone(telefone);
            perfilAdvogado.setOab(oab);

            perfilAdvogado = advogadoDAO.atualizar(perfilAdvogado);
            carregarPerfil();

            if (onAlteradoCallback != null) {
                onAlteradoCallback.run();
            }
            notificarStatus("Dados do advogado salvos com sucesso.");
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            if (msg.contains("23505") || msg.toLowerCase().contains("unique index")) {
                alertaAviso("Já existe um advogado cadastrado com este CPF ou OAB.");
            } else {
                alertaErro("Não foi possível salvar os dados do advogado. Verifique os campos e tente novamente.");
            }
        }
    }

    private void notificarStatus(String msg) {
        if (statusCallback != null) statusCallback.accept(msg);
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private void alertaAviso(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setHeaderText("Atenção");
        a.showAndWait();
    }

    private void alertaErro(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Erro");
        a.showAndWait();
    }
}