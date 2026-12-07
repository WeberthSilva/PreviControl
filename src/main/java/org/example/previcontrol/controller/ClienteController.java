package org.example.previcontrol.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

import org.example.previcontrol.dao.ClienteDAO;
import org.example.previcontrol.model.Cliente;

public class ClienteController {

    private final ClienteDAO clienteDAO = new ClienteDAO();

    private final ObservableList<Cliente> clientesObs =
            FXCollections.observableArrayList();

    private Cliente clienteSelecionado;

    private Consumer<String> statusCallback;
    private Runnable onAlteradoCallback;

    @FXML
    private TextField txtClienteNome, txtClienteCpf,
            txtClienteTelefone, txtClienteObs, txtBuscaCliente;

    @FXML
    private DatePicker dpClienteNascimento;

    @FXML
    private TableView<Cliente> tblClientes;

    @FXML
    private TableColumn<Cliente, String> colClienteId,
            colClienteNome, colClienteCpf, colClienteTelefone,
            colClienteIdade, colClienteObs;

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu");

    @FXML
    public void initialize() {

        configurarDataNascimento();

        tblClientes.setItems(clientesObs);

        colClienteId.setCellValueFactory(c ->
                new SimpleStringProperty(
                        String.valueOf(c.getValue().getId())));

        colClienteNome.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getNome()));

        colClienteCpf.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getCpf()));

        colClienteTelefone.setCellValueFactory(c ->
                new SimpleStringProperty(
                        nvl(c.getValue().getTelefone())));

        colClienteIdade.setCellValueFactory(c ->
                new SimpleStringProperty(
                        c.getValue().getDataNascimento() == null
                                ? "-"
                                : String.valueOf(
                                c.getValue().calcularIdade())
                ));

        colClienteObs.setCellValueFactory(c ->
                new SimpleStringProperty(
                        nvl(c.getValue().getObservacao())));

        tblClientes.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldV, c) -> {

                    clienteSelecionado = c;

                    if (c != null) {
                        txtClienteNome.setText(c.getNome());
                        txtClienteCpf.setText(c.getCpf());

                        txtClienteTelefone.setText(
                                nvl(c.getTelefone()));

                        dpClienteNascimento.setValue(
                                c.getDataNascimento());

                        txtClienteObs.setText(
                                nvl(c.getObservacao()));
                    }
                });

        carregarClientes();
    }

    // Configura o formato brasileiro da data de nascimento.
    private void configurarDataNascimento() {

        dpClienteNascimento.setEditable(true);
        dpClienteNascimento.setPromptText("DD/MM/AAAA");

        dpClienteNascimento.setConverter(
                new StringConverter<LocalDate>() {

                    @Override
                    public String toString(LocalDate data) {
                        return data == null
                                ? ""
                                : data.format(FORMATO_DATA);
                    }

                    @Override
                    public LocalDate fromString(String texto) {
                        return interpretarData(texto);
                    }
                });
    }

    public void configurar(
            Consumer<String> statusCallback,
            Runnable onAlteradoCallback) {

        this.statusCallback = statusCallback;
        this.onAlteradoCallback = onAlteradoCallback;
    }

    // Validação dos dígitos verificadores do CPF.
    private boolean cpfValido(String cpf) {

        if (cpf == null || cpf.length() != 11) {
            return false;
        }

        if (cpf.matches("(\\d)\\1{10}")) {
            return false;
        }

        int soma1 = 0;

        for (int i = 0; i < 9; i++) {
            soma1 += (cpf.charAt(i) - '0') * (10 - i);
        }

        int dig1 = 11 - (soma1 % 11);

        if (dig1 >= 10) {
            dig1 = 0;
        }

        if (dig1 != (cpf.charAt(9) - '0')) {
            return false;
        }

        int soma2 = 0;

        for (int i = 0; i < 10; i++) {
            soma2 += (cpf.charAt(i) - '0') * (11 - i);
        }

        int dig2 = 11 - (soma2 % 11);

        if (dig2 >= 10) {
            dig2 = 0;
        }

        return dig2 == (cpf.charAt(10) - '0');
    }

    public List<Cliente> listarTodos() {
        return clienteDAO.listarTodos();
    }

    @FXML
    private void salvarCliente() {

        try {

            String nome = txtClienteNome.getText().trim();

            String cpf = normalizarCpf(
                    txtClienteCpf.getText());

            if (nome.isEmpty() || cpf.isEmpty()) {

                alertaAviso(
                        "Preencha pelo menos Nome e CPF do cliente.");

                return;
            }

            if (!cpfValido(cpf)) {

                alertaAviso(
                        "Informe um CPF válido com 11 dígitos.");

                return;
            }

            LocalDate dataNascimento;

            try {

                dataNascimento = lerDataNascimento();

            } catch (IllegalArgumentException e) {

                alertaAviso(
                        "Informe uma data válida no formato DD/MM/AAAA.");

                return;
            }

            if (dataNascimento != null
                    && dataNascimento.isAfter(LocalDate.now())) {

                alertaAviso(
                        "A data de nascimento não pode ser uma data futura.");

                return;
            }

            if (clienteSelecionado == null) {

                Cliente novo = new Cliente(
                        nome,
                        cpf,
                        txtClienteTelefone.getText().trim(),
                        dataNascimento,
                        txtClienteObs.getText().trim()
                );

                clienteDAO.salvar(novo);

                notificarStatus(
                        "Cliente cadastrado com sucesso.");

            } else {

                clienteSelecionado.setNome(nome);
                clienteSelecionado.setCpf(cpf);

                clienteSelecionado.setTelefone(
                        txtClienteTelefone.getText().trim());

                clienteSelecionado.setDataNascimento(
                        dataNascimento);

                clienteSelecionado.setObservacao(
                        txtClienteObs.getText().trim());

                clienteDAO.atualizar(clienteSelecionado);

                notificarStatus(
                        "Cliente atualizado com sucesso.");
            }

            limparCliente();
            carregarClientes();

            if (onAlteradoCallback != null) {
                onAlteradoCallback.run();
            }

        } catch (Exception e) {

            String msg = e.getMessage() != null
                    ? e.getMessage()
                    : "";

            if (msg.contains("23505")
                    || msg.toLowerCase().contains("unique index")) {

                alertaAviso(
                        "Já existe um cliente cadastrado com este CPF.");

            } else {

                alertaErro(
                        "Não foi possível guardar os dados do cliente. "
                                + "Verifique os campos e tente novamente.");
            }
        }
    }

    // Lê a data sem apagar o conteúdo do campo.
    private LocalDate lerDataNascimento() {

        String texto = dpClienteNascimento
                .getEditor().getText();

        return interpretarData(texto);
    }

    // Aceita datas digitadas ou selecionadas pelo calendário.
    private LocalDate interpretarData(String texto) {

        if (texto == null || texto.isBlank()) {
            return null;
        }

        texto = texto.trim();

        for (String pattern : List.of(
                "d/M/uuuu",
                "uuuu-MM-dd")) {

            try {

                DateTimeFormatter formato =
                        DateTimeFormatter.ofPattern(pattern)
                                .withResolverStyle(
                                        ResolverStyle.STRICT);

                return LocalDate.parse(texto, formato);

            } catch (DateTimeParseException ignored) {
            }
        }

        throw new IllegalArgumentException(
                "Data de nascimento inválida.");
    }

    @FXML
    private void excluirCliente() {

        if (clienteSelecionado == null) {

            alertaAviso(
                    "Selecione um cliente na tabela para excluir.");

            return;
        }

        try {

            if (!ValidacoesController.confirmar(
                    "Confirma a exclusão deste registro?")) {

                return;
            }

            clienteDAO.remover(clienteSelecionado.getId());

            limparCliente();
            carregarClientes();

            if (onAlteradoCallback != null) {
                onAlteradoCallback.run();
            }

            notificarStatus("Cliente excluído.");

        } catch (Exception e) {

            alertaErro(
                    "Não foi possível excluir o cliente "
                            + "(verifique se há pedidos vinculados).");
        }
    }

    @FXML
    private void limparCliente() {

        clienteSelecionado = null;

        txtClienteNome.clear();
        txtClienteCpf.clear();
        txtClienteTelefone.clear();

        dpClienteNascimento.setValue(null);
        dpClienteNascimento.getEditor().clear();

        txtClienteObs.clear();

        tblClientes.getSelectionModel().clearSelection();

        txtClienteNome.requestFocus();
    }

    @FXML
    private void filtrarClientes() {

        String filtro = txtBuscaCliente
                .getText().trim().toLowerCase();

        List<Cliente> todos = clienteDAO.listarTodos();

        if (filtro.isEmpty()) {

            clientesObs.setAll(todos);

        } else {

            clientesObs.setAll(
                    todos.stream()
                            .filter(c ->
                                    c.getNome().toLowerCase()
                                            .contains(filtro)
                                            || c.getCpf().toLowerCase()
                                            .contains(filtro))
                            .collect(Collectors.toList())
            );
        }
    }

    private void carregarClientes() {
        clientesObs.setAll(clienteDAO.listarTodos());
    }

    private void notificarStatus(String msg) {

        if (statusCallback != null) {
            statusCallback.accept(msg);
        }
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private void alertaAviso(String msg) {

        Alert a = new Alert(
                Alert.AlertType.WARNING,
                msg,
                ButtonType.OK);

        a.setHeaderText("Atenção");
        a.showAndWait();
    }

    private void alertaErro(String msg) {

        Alert a = new Alert(
                Alert.AlertType.ERROR,
                msg,
                ButtonType.OK);

        a.setHeaderText("Erro");
        a.showAndWait();
    }

    // Aceita CPF com ou sem pontuação.
    private String normalizarCpf(String cpf) {

        return cpf == null
                ? ""
                : cpf.replaceAll("\\D", "");
    }
}