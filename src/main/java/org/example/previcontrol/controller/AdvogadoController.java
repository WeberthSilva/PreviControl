package org.example.previcontrol.controller;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.previcontrol.dao.AdvogadoDAO;
import org.example.previcontrol.model.Advogado;

public class AdvogadoController {

  private final AdvogadoDAO advogadoDAO = new AdvogadoDAO();
  private final ObservableList<Advogado> advogadosObs =
FXCollections.observableArrayList();
  private Advogado advogadoSelecionado;

 private Consumer<String> statusCallback;
 private Runnable onAlteradoCallback;

  @FXML private TextField txtAdvogadoNome, txtAdvogadoCpf,
txtAdvogadoTelefone, txtAdvogadoOab, txtBuscaAdvogado;
  @FXML private TableView<Advogado> tblAdvogados;
  @FXML private TableColumn<Advogado, String> colAdvogadoId,
colAdvogadoNome, colAdvogadoCpf, colAdvogadoTelefone, colAdvogadoOab;

  @FXML
  public void initialize() {
   tblAdvogados.setItems(advogadosObs);
   colAdvogadoId.setCellValueFactory(a -> new
SimpleStringProperty(String.valueOf(a.getValue().getId())));
   colAdvogadoNome.setCellValueFactory(a -> new
SimpleStringProperty(a.getValue().getNome()));
   colAdvogadoCpf.setCellValueFactory(a -> new

SimpleStringProperty(a.getValue().getCpf()));
   colAdvogadoTelefone.setCellValueFactory(a -> new
SimpleStringProperty(nvl(a.getValue().getTelefone())));
   colAdvogadoOab.setCellValueFactory(a -> new
SimpleStringProperty(a.getValue().getOab()));

    tblAdvogados.getSelectionModel().selectedItemProperty().addListener((obs,
oldV, a) -> {
       advogadoSelecionado = a;
       if (a != null) {
          txtAdvogadoNome.setText(a.getNome());
          txtAdvogadoCpf.setText(a.getCpf());
          txtAdvogadoTelefone.setText(nvl(a.getTelefone()));
          txtAdvogadoOab.setText(a.getOab());
       }
    });

     carregarAdvogados();
 }

 public void configurar(Consumer<String> statusCallback, Runnable
onAlteradoCallback) {
   this.statusCallback = statusCallback;
   this.onAlteradoCallback = onAlteradoCallback;
 }

 public List<Advogado> listarTodos() {
   return advogadoDAO.listarTodos();
 }

    @FXML
    private void salvarAdvogado() {
        try {
            String nome = txtAdvogadoNome.getText().trim();
            String cpfBruto = txtAdvogadoCpf.getText().trim();
            String oab = txtAdvogadoOab.getText().trim().toUpperCase();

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

            if (advogadoSelecionado == null) {
                Advogado novo = new Advogado(
                        nome,
                        cpf,
                        txtAdvogadoTelefone.getText().trim(),
                        oab
                );
                advogadoDAO.salvar(novo);
                notificarStatus("Advogado salvo com sucesso.");
            } else {
                advogadoSelecionado.setNome(nome);
                advogadoSelecionado.setCpf(cpf);
                advogadoSelecionado.setTelefone(txtAdvogadoTelefone.getText().trim());
                advogadoSelecionado.setOab(oab);
                advogadoDAO.atualizar(advogadoSelecionado);
                notificarStatus("Advogado atualizado com sucesso.");
            }

            limparAdvogado();
            carregarAdvogados();
            if (onAlteradoCallback != null) {
                onAlteradoCallback.run();
            }
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            if (msg.contains("23505") || msg.toLowerCase().contains("unique index")) {
                alertaAviso("Já existe um advogado cadastrado com este CPF ou OAB.");
            } else {
                alertaErro("Não foi possível salvar os dados do advogado. Verifique os campos e tente novamente.");
            }
        }
    }

 @FXML
 private void excluirAdvogado() {
   if (advogadoSelecionado == null) {
      alertaAviso("Selecione um advogado para excluir.");
      return;
   }
   try {
       if (!ValidacoesController.confirmar("Confirma a exclusão deste registro?")) return;
      advogadoDAO.remover(advogadoSelecionado.getId());
      limparAdvogado();
      carregarAdvogados();
      if (onAlteradoCallback != null) onAlteradoCallback.run();
      notificarStatus("Advogado excluído.");
   } catch (Exception e) {
      alertaErro("Não foi possível excluir o advogado.");
   }
 }

 @FXML
 private void limparAdvogado() {
   advogadoSelecionado = null;
   txtAdvogadoNome.clear();

      txtAdvogadoCpf.clear();
      txtAdvogadoTelefone.clear();
      txtAdvogadoOab.clear();
      tblAdvogados.getSelectionModel().clearSelection();
  }

  @FXML
  private void filtrarAdvogados() {
    String filtro = txtBuscaAdvogado.getText().trim().toLowerCase();
    List<Advogado> todos = advogadoDAO.listarTodos();
    if (filtro.isEmpty()) {
       advogadosObs.setAll(todos);
    } else {
       advogadosObs.setAll(todos.stream()
             .filter(a -> a.getNome().toLowerCase().contains(filtro) ||
a.getOab().toLowerCase().contains(filtro))
             .collect(Collectors.toList()));
    }
  }

 private void carregarAdvogados() {
   advogadosObs.setAll(advogadoDAO.listarTodos());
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
    private String normalizarCpf(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    private boolean cpfValido(String cpf) {
        if (cpf == null || cpf.length() != 11 || cpf.matches("(\\d)\\1{10}")) {
            return false;
        }
        int soma1 = 0;
        for (int i = 0; i < 9; i++) soma1 += (cpf.charAt(i) - '0') * (10 - i);
        int dig1 = 11 - (soma1 % 11);
        if (dig1 >= 10) dig1 = 0;
        if (dig1 != (cpf.charAt(9) - '0')) return false;

        int soma2 = 0;
        for (int i = 0; i < 10; i++) soma2 += (cpf.charAt(i) - '0') * (11 - i);
        int dig2 = 11 - (soma2 % 11);
        if (dig2 >= 10) dig2 = 0;
        return dig2 == (cpf.charAt(10) - '0');
    }
}
