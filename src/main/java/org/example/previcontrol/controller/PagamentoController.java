package org.example.previcontrol.controller;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.example.previcontrol.dao.PagamentoDAO;
import org.example.previcontrol.dao.PedidoDAO;
import org.example.previcontrol.model.Pagamento;
import org.example.previcontrol.model.PedidoAposentadoria;
import org.example.previcontrol.model.enums.StatusPagamento;

public class PagamentoController {
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MOEDA_BR = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

    private final PagamentoDAO pagamentoDAO = new PagamentoDAO();
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final ObservableList<Pagamento> pagamentos = FXCollections.observableArrayList();
    private Consumer<String> statusCallback;

    @FXML private ComboBox<PedidoAposentadoria> cbPagamentoPedido;
    @FXML private TextField txtPagamentoValor;
    @FXML private DatePicker dpPagamentoVencimento;
    @FXML private ComboBox<StatusPagamento> cbPagamentoStatus, cbFiltroStatusPagamento;
    @FXML private TableView<Pagamento> tblPagamentos;
    @FXML private TableColumn<Pagamento, String> colPagamentoId, colPagamentoPedido,
            colPagamentoCliente, colPagamentoValor, colPagamentoVencimento, colPagamentoStatus;

    @FXML
    public void initialize() {
        tblPagamentos.setItems(pagamentos);
        colPagamentoId.setCellValueFactory(p -> new SimpleStringProperty(String.valueOf(p.getValue().getId())));
        colPagamentoPedido.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getPedido() != null ? p.getValue().getPedido().toString() : ""));
        colPagamentoCliente.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getPedido() != null && p.getValue().getPedido().getCliente() != null
                        ? p.getValue().getPedido().getCliente().getNome()
                        : ""));
        colPagamentoValor.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getValor() != null ? MOEDA_BR.format(p.getValue().getValor()) : MOEDA_BR.format(BigDecimal.ZERO)));
        colPagamentoVencimento.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getDataVencimento() != null ? p.getValue().getDataVencimento().format(DATA_BR) : ""));
        colPagamentoStatus.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getStatus() != null ? p.getValue().getStatus().getDescricao() : ""));

        cbPagamentoStatus.setItems(FXCollections.observableArrayList(StatusPagamento.values()));
        cbFiltroStatusPagamento.setItems(FXCollections.observableArrayList(StatusPagamento.values()));
        cbPagamentoStatus.setValue(StatusPagamento.PENDENTE);
        dpPagamentoVencimento.setValue(LocalDate.now());

        carregarPedidosDisponiveis();
        carregarPagamentos();
    }

    public void configurar(Consumer<String> callback) {
        this.statusCallback = callback;
    }

    public void carregarPedidosDisponiveis() {
        cbPagamentoPedido.setItems(FXCollections.observableArrayList(pedidoDAO.listarComDetalhes()));
        cbPagamentoPedido.setValue(null);
        cbPagamentoPedido.getSelectionModel().clearSelection();
    }

    @FXML
    private void salvarPagamento() {
        try {
            PedidoAposentadoria pedido = cbPagamentoPedido.getValue();
            LocalDate vencimento = dpPagamentoVencimento.getValue();
            StatusPagamento status = cbPagamentoStatus.getValue();

            if (pedido == null || vencimento == null || status == null) {
                aviso("Selecione pedido, vencimento e status.");
                return;
            }

            // Regra 1: impede mais de um pagamento para o mesmo pedido
            boolean jaExiste = pagamentoDAO.listarComPedido().stream()
                    .anyMatch(p -> p.getPedido() != null
                            && Objects.equals(p.getPedido().getId(), pedido.getId()));
            if (jaExiste) {
                aviso("Este pedido já possui um pagamento cadastrado.");
                return;
            }

            BigDecimal valor = new BigDecimal(txtPagamentoValor.getText().trim().replace(',', '.'));
            if (valor.signum() <= 0 || valor.scale() > 2 || valor.compareTo(new BigDecimal("9999999999.99")) > 0) {
                aviso("Informe um valor positivo com até duas casas decimais.");
                return;
            }

            // Regra 2: se o pedido tem honorários definidos, exige ou avisa se o valor for diferente
            BigDecimal honorarios = pedido.getValorHonorarios();
            if (honorarios != null && honorarios.signum() > 0 && valor.compareTo(honorarios) != 0) {
                aviso("O valor do pagamento deve ser igual aos honorários do pedido (" + MOEDA_BR.format(honorarios) + ").");
                return;
            }

            if (status == StatusPagamento.ATRASADO && !vencimento.isBefore(LocalDate.now())) {
                aviso("O vencimento ainda não passou.");
                return;
            }

            LocalDate dataPagamento = status == StatusPagamento.PAGO ? LocalDate.now() : null;
            if (dataPagamento != null && !ValidacoesController.confirmar("Registrar como pago na data de hoje?")) {
                return;
            }

            Pagamento novo = new Pagamento(pedido, valor, vencimento, dataPagamento, status);
            novo.verificarAtraso();
            pagamentoDAO.salvar(novo);

            txtPagamentoValor.clear();
            cbPagamentoStatus.setValue(StatusPagamento.PENDENTE);
            carregarPagamentos();
            notificar("Pagamento salvo com sucesso.");
        } catch (NumberFormatException e) {
            aviso("Valor inválido. Exemplo: 850,00.");
        } catch (Exception e) {
            erro("Não foi possível salvar o pagamento: " + e.getMessage());
        }
    }

    @FXML
    private void marcarPagamentoComoPago() {
        Pagamento pagamento = tblPagamentos.getSelectionModel().getSelectedItem();
        if (pagamento == null) {
            aviso("Selecione um pagamento na tabela.");
            return;
        }
        if (pagamento.getStatus() == StatusPagamento.PAGO) {
            aviso("Este pagamento já está pago.");
            return;
        }
        if (!ValidacoesController.confirmar("Registrar o pagamento na data de hoje?")) {
            return;
        }
        try {
            pagamento.marcarComoPago(LocalDate.now());
            pagamentoDAO.atualizar(pagamento);
            carregarPagamentos();
            notificar("Pagamento recebido.");
        } catch (Exception e) {
            erro("Não foi possível atualizar o pagamento: " + e.getMessage());
        }
    }

    @FXML
    private void excluirPagamento() {
        Pagamento pagamento = tblPagamentos.getSelectionModel().getSelectedItem();
        if (pagamento == null) {
            aviso("Selecione um pagamento na tabela.");
            return;
        }
        if (!ValidacoesController.confirmar("Confirma a exclusão deste pagamento?")) {
            return;
        }
        try {
            pagamentoDAO.remover(pagamento.getId());
            carregarPagamentos();
            notificar("Pagamento excluído.");
        } catch (Exception e) {
            erro("Não foi possível excluir o pagamento: " + e.getMessage());
        }
    }

    static void atualizarAtrasos(PagamentoDAO dao) {
        for (Pagamento p : dao.listarComPedido()) {
            StatusPagamento anterior = p.getStatus();
            p.verificarAtraso();
            if (p.getStatus() != anterior) {
                dao.atualizar(p);
            }
        }
    }

    @FXML
    private void filtrarPagamentos() {
        try {
            atualizarAtrasos(pagamentoDAO);
            StatusPagamento filtro = cbFiltroStatusPagamento.getValue();
            pagamentos.setAll(filtro == null
                    ? pagamentoDAO.listarComPedido()
                    : pagamentoDAO.relatorioPorStatus(filtro));
        } catch (Exception e) {
            erro("Não foi possível carregar os pagamentos: " + e.getMessage());
        }
    }

    @FXML
    private void carregarPagamentos() {
        cbFiltroStatusPagamento.setValue(null);
        cbFiltroStatusPagamento.getSelectionModel().clearSelection();
        filtrarPagamentos();
    }

    private void notificar(String mensagem) {
        if (statusCallback != null) {
            statusCallback.accept(mensagem);
        }
    }

    private void aviso(String mensagem) {
        new Alert(Alert.AlertType.WARNING, mensagem, ButtonType.OK).showAndWait();
    }

    private void erro(String mensagem) {
        new Alert(Alert.AlertType.ERROR, mensagem, ButtonType.OK).showAndWait();
    }
}