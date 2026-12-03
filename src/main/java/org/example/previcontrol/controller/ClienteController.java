package org.example.previcontrol.controller;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.previcontrol.dao.ClienteDAO;
import org.example.previcontrol.model.Cliente;

public class ClienteController {

  private final ClienteDAO clienteDAO = new ClienteDAO();
  private final ObservableList<Cliente> clientesObs =
FXCollections.observableArrayList();
  private Cliente clienteSelecionado;

    private Consumer<String> statusCallback;
    private Runnable onAlteradoCallback;

    @FXML private TextField txtClienteNome, txtClienteCpf, txtClienteTelefone,

txtClienteObs, txtBuscaCliente;
  @FXML private DatePicker dpClienteNascimento;
  @FXML private TableView<Cliente> tblClientes;
  @FXML private TableColumn<Cliente, String> colClienteId, colClienteNome,
colClienteCpf, colClienteTelefone, colClienteIdade, colClienteObs;

  @FXML
  public void initialize() {
   tblClientes.setItems(clientesObs);
   colClienteId.setCellValueFactory(c -> new
SimpleStringProperty(String.valueOf(c.getValue().getId())));
   colClienteNome.setCellValueFactory(c -> new
SimpleStringProperty(c.getValue().getNome()));
   colClienteCpf.setCellValueFactory(c -> new
SimpleStringProperty(c.getValue().getCpf()));
   colClienteTelefone.setCellValueFactory(c -> new
SimpleStringProperty(nvl(c.getValue().getTelefone())));
   colClienteIdade.setCellValueFactory(c -> new
SimpleStringProperty(String.valueOf(c.getValue().calcularIdade())));
   colClienteObs.setCellValueFactory(c -> new
SimpleStringProperty(nvl(c.getValue().getObservacao())));

    tblClientes.getSelectionModel().selectedItemProperty().addListener((obs,
oldV, c) -> {
       clienteSelecionado = c;
       if (c != null) {
          txtClienteNome.setText(c.getNome());
          txtClienteCpf.setText(c.getCpf());
          txtClienteTelefone.setText(nvl(c.getTelefone()));
          dpClienteNascimento.setValue(c.getDataNascimento());
          txtClienteObs.setText(nvl(c.getObservacao()));
       }
    });

     carregarClientes();
 }

 public void configurar(Consumer<String> statusCallback, Runnable
onAlteradoCallback) {
   this.statusCallback = statusCallback;
   this.onAlteradoCallback = onAlteradoCallback;

 }

 public List<Cliente> listarTodos() {
   return clienteDAO.listarTodos();
 }

 @FXML
 private void salvarCliente() {
   try {
     String textoData = dpClienteNascimento.getEditor().getText().trim();
java.time.LocalDate nascimento = null;

if (!textoData.isEmpty()) {
    try {
        nascimento = java.time.LocalDate.parse(
            textoData,
            java.time.format.DateTimeFormatter.ofPattern("d/M/uuuu")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT)
        );
    } catch (java.time.format.DateTimeParseException e) {
        alertaAviso("Data invalida. Use DD/MM/AAAA.");
        return;
    }
}
String nome = txtClienteNome.getText().trim();
     String cpf = txtClienteCpf.getText().trim();
     if (nome.isEmpty() || cpf.isEmpty()) {
        alertaAviso("Preencha pelo menos Nome e CPF do cliente.");
        return;
     }
     if (!cpf.matches("[0-9.\\- ]+") || !ValidacoesController.cpfValido(cpf)) {
        alertaAviso("CPF inválido. Confira os 11 dígitos.");
        return;
     }
     cpf = cpf.replaceAll("[^0-9]", "");
     if (nascimento != null && nascimento.isAfter(java.time.LocalDate.now())) {
        alertaAviso("A data de nascimento não pode estar no futuro.");
        return;
     }
     if (clienteSelecionado == null) {
        Cliente novo = new Cliente(nome, cpf, txtClienteTelefone.getText().trim(),
nascimento, txtClienteObs.getText().trim());
        clienteDAO.salvar(novo);
        notificarStatus("Cliente salvo com sucesso.");
     } else {
        clienteSelecionado.setNome(nome);
        clienteSelecionado.setCpf(cpf);
        clienteSelecionado.setTelefone(txtClienteTelefone.getText().trim());

clienteSelecionado.setDataNascimento(nascimento);
          clienteSelecionado.setObservacao(txtClienteObs.getText().trim());
          clienteDAO.atualizar(clienteSelecionado);
          notificarStatus("Cliente atualizado com sucesso.");
       }
       limparCliente();
       carregarClientes();
       if (onAlteradoCallback != null) onAlteradoCallback.run();
    } catch (Exception e) {
       alertaErro("Erro ao salvar cliente: " + e.getMessage());
    }
  }

 @FXML
 private void excluirCliente() {
   if (clienteSelecionado == null) {

      alertaAviso("Selecione um cliente na tabela para excluir.");
      return;
    }
    try {
       if (!ValidacoesController.confirmar("Confirma a exclusão deste registro?")) return;
       clienteDAO.remover(clienteSelecionado.getId());
       limparCliente();
       carregarClientes();
       if (onAlteradoCallback != null) onAlteradoCallback.run();
       notificarStatus("Cliente excluído.");
    } catch (Exception e) {
       alertaErro("Não foi possível excluir o cliente (verifique se há pedidos vinculados).");
    }
  }

  @FXML
  private void limparCliente() {
    clienteSelecionado = null;
    txtClienteNome.clear();
    txtClienteCpf.clear();
    txtClienteTelefone.clear();
    dpClienteNascimento.setValue(null); dpClienteNascimento.getEditor().clear();
    txtClienteObs.clear();
    tblClientes.getSelectionModel().clearSelection();
  }

  @FXML
  private void filtrarClientes() {
    String filtro = txtBuscaCliente.getText().trim().toLowerCase();
    List<Cliente> todos = clienteDAO.listarTodos();
    if (filtro.isEmpty()) {
       clientesObs.setAll(todos);
    } else {
       clientesObs.setAll(todos.stream()
             .filter(c -> c.getNome().toLowerCase().contains(filtro) ||
c.getCpf().toLowerCase().contains(filtro))
             .collect(Collectors.toList()));
    }
  }

  private void carregarClientes() {

        clientesObs.setAll(clienteDAO.listarTodos());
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
