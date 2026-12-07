package org.example.previcontrol.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.example.previcontrol.dao.PagamentoDAO;
import org.example.previcontrol.dao.PedidoDAO;
import org.example.previcontrol.model.Pagamento;
import org.example.previcontrol.model.PedidoAposentadoria;
import org.example.previcontrol.model.enums.FormaPagamento;
import org.example.previcontrol.model.enums.StatusPagamento;

public class PagamentoController {
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MOEDA_BR = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));
    private static final boolean DIVIDIR_VALOR_TOTAL_ENTRE_PARCELAS = false;

    private Pagamento pagamentoSelecionado;

    private final PagamentoDAO pagamentoDAO = new PagamentoDAO();
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final ObservableList<Pagamento> pagamentos = FXCollections.observableArrayList();
    private Consumer<String> statusCallback;

    @FXML private Label lblResumoPedido;
    @FXML private Label lblResumoStatus;
    @FXML private ComboBox<PedidoAposentadoria> cbPagamentoPedido;
    @FXML private TextField txtPagamentoValor;
    @FXML private TextField txtParcelas;
    @FXML private DatePicker dpPagamentoVencimento;
    @FXML private DatePicker dpPagamentoRecebimento;
    @FXML private ComboBox<FormaPagamento> cbFormaPagamento;
    @FXML private ComboBox<StatusPagamento> cbPagamentoStatus, cbFiltroStatusPagamento;
    @FXML private TableView<Pagamento> tblPagamentos;
    @FXML private TableColumn<Pagamento, String> colPagamentoId, colPagamentoPedido,
            colPagamentoCliente, colPagamentoValor, colPagamentoVencimento,
            colPagamentoDataPgto, colPagamentoForma, colPagamentoStatus;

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
                p.getValue().getDataVencimento() != null ? p.getValue().getDataVencimento().format(DATA_BR) : "-"));

        if (colPagamentoDataPgto != null) {
            colPagamentoDataPgto.setCellValueFactory(p -> new SimpleStringProperty(
                    statusEfetivo(p.getValue()) == StatusPagamento.PAGO && p.getValue().getDataPagamento() != null
                            ? p.getValue().getDataPagamento().format(DATA_BR)
                            : "-"));
        }

        if (colPagamentoForma != null) {
            colPagamentoForma.setCellValueFactory(p -> new SimpleStringProperty(
                    p.getValue().getFormaPagamento() != null ? p.getValue().getFormaPagamento().getDescricao() : "-"));
        }

        colPagamentoStatus.setCellValueFactory(p -> {
            StatusPagamento efetivo = statusEfetivo(p.getValue());
            return new SimpleStringProperty(efetivo != null ? efetivo.getDescricao() : "");
        });

        colPagamentoStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(item);
                Pagamento rowItem = getTableRow() != null ? getTableRow().getItem() : null;
                StatusPagamento status = rowItem != null ? statusEfetivo(rowItem) : null;

                if (isSelected()) {
                    setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold;");
                    return;
                }

                if (status == StatusPagamento.PAGO) {
                    setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
                } else if (status == StatusPagamento.ATRASADO) {
                    setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
                } else if (status == StatusPagamento.PENDENTE) {
                    setStyle("-fx-text-fill: #b45309; -fx-font-weight: bold;");
                } else {
                    setStyle("");
                }
            }
        });

        cbPagamentoStatus.setItems(FXCollections.observableArrayList(StatusPagamento.values()));
        cbFiltroStatusPagamento.setItems(FXCollections.observableArrayList(StatusPagamento.values()));
        cbPagamentoStatus.setValue(StatusPagamento.PENDENTE);

        if (cbFormaPagamento != null) {
            cbFormaPagamento.setItems(FXCollections.observableArrayList(FormaPagamento.values()));
        }

        carregarPedidosDisponiveis();

        cbPagamentoPedido.valueProperty().addListener((obs, antigo, novoPedido) -> {
            atualizarTelaComPedido(novoPedido);
        });

        tblPagamentos.getSelectionModel().selectedItemProperty().addListener((obs, antiga, selecionada) -> {
            pagamentoSelecionado = selecionada;
            if (selecionada != null) {
                if (selecionada.getPedido() != null) {
                    cbPagamentoPedido.getItems().stream()
                            .filter(p -> Objects.equals(p.getId(), selecionada.getPedido().getId()))
                            .findFirst()
                            .ifPresent(cbPagamentoPedido::setValue);
                }
                StatusPagamento efetivo = statusEfetivo(selecionada);
                if (efetivo != null) {
                    cbPagamentoStatus.setValue(efetivo);
                }
                if (dpPagamentoVencimento != null) {
                    dpPagamentoVencimento.setValue(selecionada.getDataVencimento());
                }
                if (dpPagamentoRecebimento != null) {
                    dpPagamentoRecebimento.setValue(selecionada.getDataPagamento());
                }
                if (cbFormaPagamento != null) {
                    cbFormaPagamento.setValue(selecionada.getFormaPagamento());
                }
                if (selecionada.getValor() != null) {
                    txtPagamentoValor.setText(selecionada.getValor().toPlainString());
                }
                if (txtParcelas != null) {
                    txtParcelas.setText("1");
                }
            }
            tblPagamentos.refresh();
        });

        atualizarTelaComPedido(cbPagamentoPedido.getValue());
    }

    public void configurar(Consumer<String> callback) {
        this.statusCallback = callback;
    }

    public void carregarPedidosDisponiveis() {
        cbPagamentoPedido.setItems(FXCollections.observableArrayList(pedidoDAO.listarComDetalhes()));
        cbPagamentoPedido.setValue(null);
        cbPagamentoPedido.getSelectionModel().clearSelection();
        atualizarTelaComPedido(null);
    }

    private void atualizarTelaComPedido(PedidoAposentadoria pedido) {
        try {
            pagamentoDAO.atualizarAtrasosPendentes();
            List<Pagamento> todos = pagamentoDAO.listarComPedido();
            List<Pagamento> escopoPedido = pedido == null
                    ? List.of()
                    : todos.stream()
                    .filter(p -> p.getPedido() != null
                            && Objects.equals(p.getPedido().getId(), pedido.getId()))
                    .toList();

            StatusPagamento filtroStatus = cbFiltroStatusPagamento.getValue();
            List<Pagamento> base = pedido == null ? todos : escopoPedido;
            List<Pagamento> filtrados = base.stream()
                    .filter(p -> filtroStatus == null || statusEfetivo(p) == filtroStatus)
                    .toList();

            pagamentos.setAll(filtrados);
            atualizarResumoPedido(pedido, escopoPedido);
            atualizarResumoStatus(pedido != null, escopoPedido);
        } catch (Exception e) {
            erro("Não foi possível atualizar os pagamentos: " + e.getMessage());
        }
    }

    @FXML
    private void salvarPagamento() {
        try {
            PedidoAposentadoria pedido = cbPagamentoPedido.getValue();
            LocalDate vencimento = dpPagamentoVencimento != null ? dpPagamentoVencimento.getValue() : null;
            StatusPagamento status = cbPagamentoStatus.getValue();

            if (pedido == null || status == null) {
                aviso("Selecione um pedido e o status.");
                return;
            }

            if (vencimento == null && status != StatusPagamento.PAGO) {
                aviso("Informe a data de vencimento para pagamentos pendentes ou vencidos.");
                return;
            }

            if (status == StatusPagamento.ATRASADO
                    && vencimento != null
                    && !vencimento.isBefore(LocalDate.now())) {
                aviso("O vencimento ainda não passou.");
                return;
            }

            boolean editando = pagamentoSelecionado != null;
            int qtdParcelas = editando ? 1 : lerQuantidadeParcelas();
            if (qtdParcelas < 1) {
                return;
            }

            if (qtdParcelas > 1 && vencimento == null) {
                aviso("Informe a data do 1º vencimento para gerar várias parcelas.");
                return;
            }

            BigDecimal valorBase;
            String textoValor = txtPagamentoValor.getText() != null ? txtPagamentoValor.getText().trim() : "";

            if (!editando && qtdParcelas > 1 && textoValor.isEmpty()) {
                BigDecimal honorarios = pedido.getValorHonorarios();
                if (honorarios == null || honorarios.signum() <= 0) {
                    aviso("O pedido não possui valor de honorários cadastrado e o campo Valor está vazio.");
                    return;
                }
                valorBase = honorarios.setScale(2, RoundingMode.HALF_UP);
            } else {
                BigDecimal informado = lerValorPagamento();
                if (informado == null) {
                    return;
                }
                valorBase = informado;
            }

            BigDecimal valorParcelaBase = qtdParcelas > 1
                    ? valorBase.divide(BigDecimal.valueOf(qtdParcelas), 2, RoundingMode.DOWN)
                    : valorBase;
            BigDecimal restoCentavos = qtdParcelas > 1
                    ? valorBase.subtract(valorParcelaBase.multiply(BigDecimal.valueOf(qtdParcelas)))
                    : BigDecimal.ZERO;

            if (valorParcelaBase.signum() <= 0) {
                aviso("O valor por parcela deve ser maior que zero.");
                return;
            }

            Pagamento alvo = editando ? pagamentoSelecionado : new Pagamento();

            List<Pagamento> doPedido = pagamentoDAO.listarComPedido().stream()
                    .filter(p -> p.getPedido() != null && Objects.equals(p.getPedido().getId(), pedido.getId()))
                    .toList();

            BigDecimal anteriorMesmoPedido = BigDecimal.ZERO;
            if (editando
                    && pagamentoSelecionado.getPedido() != null
                    && Objects.equals(pagamentoSelecionado.getPedido().getId(), pedido.getId())
                    && pagamentoSelecionado.getValor() != null) {
                anteriorMesmoPedido = pagamentoSelecionado.getValor();
            }

            if (!confirmarExcedenteParcelas(pedido, doPedido, valorBase, anteriorMesmoPedido)) {
                notificar("Lançamento cancelado: valor excedente não confirmado.");
                return;
            }

            FormaPagamento forma = cbFormaPagamento != null ? cbFormaPagamento.getValue() : alvo.getFormaPagamento();

            if (qtdParcelas == 1) {
                LocalDate dataPagamento = null;
                if (status == StatusPagamento.PAGO) {
                    LocalDate informada = dpPagamentoRecebimento != null ? dpPagamentoRecebimento.getValue() : null;
                    boolean jaEstavaPago = editando && statusEfetivo(pagamentoSelecionado) == StatusPagamento.PAGO;

                    if (informada != null) {
                        dataPagamento = informada;
                    } else if (jaEstavaPago && pagamentoSelecionado.getDataPagamento() != null) {
                        dataPagamento = pagamentoSelecionado.getDataPagamento();
                    } else {
                        if (!ValidacoesController.confirmar("Registrar como pago na data de hoje?")) {
                            return;
                        }
                        dataPagamento = LocalDate.now();
                    }
                }

                alvo.setPedido(pedido);
                alvo.setValor(valorParcelaBase);
                alvo.setDataVencimento(vencimento);
                alvo.setFormaPagamento(forma);
                alvo.setStatus(status);
                alvo.setDataPagamento(dataPagamento);
                alvo.verificarAtraso();

                if (editando) {
                    pagamentoDAO.atualizar(alvo);
                } else {
                    pagamentoDAO.salvar(alvo);
                }
            } else {
                LocalDate dataRecebimentoParcelas = null;
                if (status == StatusPagamento.PAGO) {
                    if (dpPagamentoRecebimento != null && dpPagamentoRecebimento.getValue() != null) {
                        dataRecebimentoParcelas = dpPagamentoRecebimento.getValue();
                    } else {
                        if (!ValidacoesController.confirmar(
                                "Registrar as " + qtdParcelas + " parcelas como pagas na data de hoje?")) {
                            return;
                        }
                        dataRecebimentoParcelas = LocalDate.now();
                    }
                }

                for (int i = 0; i < qtdParcelas; i++) {
                    BigDecimal valorParcela = (i == qtdParcelas - 1)
                            ? valorParcelaBase.add(restoCentavos)
                            : valorParcelaBase;
                    LocalDate vencParcela = vencimento.plusMonths(i);
                    Pagamento parcela = new Pagamento(
                            pedido,
                            valorParcela,
                            vencParcela,
                            dataRecebimentoParcelas,
                            forma,
                            status
                    );
                    parcela.verificarAtraso();
                    pagamentoDAO.salvar(parcela);
                }
            }

            pagamentoSelecionado = null;
            txtPagamentoValor.clear();
            if (txtParcelas != null) {
                txtParcelas.clear();
            }
            if (dpPagamentoVencimento != null) {
                dpPagamentoVencimento.setValue(null);
                dpPagamentoVencimento.getEditor().clear();
            }
            if (dpPagamentoRecebimento != null) {
                dpPagamentoRecebimento.setValue(null);
                dpPagamentoRecebimento.getEditor().clear();
            }
            if (cbFormaPagamento != null) {
                cbFormaPagamento.setValue(null);
                cbFormaPagamento.getSelectionModel().clearSelection();
            }
            cbPagamentoStatus.setValue(StatusPagamento.PENDENTE);
            tblPagamentos.getSelectionModel().clearSelection();

            atualizarTelaComPedido(pedido);
            if (editando) {
                notificar("Pagamento atualizado com sucesso.");
            } else if (qtdParcelas > 1) {
                notificar(qtdParcelas + " parcelas salvas com sucesso.");
            } else {
                notificar("Pagamento salvo com sucesso.");
            }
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
        if (statusEfetivo(pagamento) == StatusPagamento.PAGO) {
            aviso("Este pagamento já está pago.");
            return;
        }
        LocalDate dataRecebimento = (dpPagamentoRecebimento != null && dpPagamentoRecebimento.getValue() != null)
                ? dpPagamentoRecebimento.getValue()
                : LocalDate.now();
        FormaPagamento forma = cbFormaPagamento != null ? cbFormaPagamento.getValue() : pagamento.getFormaPagamento();

        if (dpPagamentoRecebimento == null || dpPagamentoRecebimento.getValue() == null) {
            if (!ValidacoesController.confirmar("Registrar o pagamento na data de hoje?")) {
                return;
            }
        }
        try {
            pagamento.marcarComoPago(dataRecebimento, forma);
            pagamentoDAO.atualizar(pagamento);
            atualizarTelaComPedido(cbPagamentoPedido.getValue());
            notificar("Pagamento recebido.");
        } catch (Exception e) {
            erro("Não foi possível atualizar o pagamento: " + e.getMessage());
        }
    }

    @FXML
    private void alterarStatusPagamento() {
        Pagamento selecionado = tblPagamentos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            aviso("Selecione um pagamento na tabela para alterar o status.");
            return;
        }

        StatusPagamento novoStatus = cbPagamentoStatus.getValue();
        if (novoStatus == null) {
            aviso("Selecione o novo status.");
            return;
        }

        StatusPagamento atualEfetivo = statusEfetivo(selecionado);
        if (novoStatus == atualEfetivo) {
            aviso("O pagamento já está com esse status.");
            return;
        }

        if (novoStatus == StatusPagamento.ATRASADO
                && selecionado.getDataVencimento() != null
                && !selecionado.getDataVencimento().isBefore(LocalDate.now())) {
            aviso("Este pagamento ainda não passou da data de vencimento.");
            return;
        }

        try {
            if (novoStatus == StatusPagamento.PAGO) {
                LocalDate dataRecebimento = (dpPagamentoRecebimento != null && dpPagamentoRecebimento.getValue() != null)
                        ? dpPagamentoRecebimento.getValue()
                        : LocalDate.now();
                FormaPagamento forma = cbFormaPagamento != null ? cbFormaPagamento.getValue() : selecionado.getFormaPagamento();
                if (dpPagamentoRecebimento == null || dpPagamentoRecebimento.getValue() == null) {
                    if (!ValidacoesController.confirmar("Registrar o pagamento como pago na data de hoje?")) {
                        return;
                    }
                }
                selecionado.marcarComoPago(dataRecebimento, forma);
            } else {
                selecionado.setStatus(novoStatus);
                selecionado.setDataPagamento(null);
            }

            pagamentoDAO.atualizar(selecionado);
            atualizarTelaComPedido(cbPagamentoPedido.getValue());
            notificar("Status do pagamento #" + selecionado.getId() + " atualizado para " + novoStatus.getDescricao() + ".");
        } catch (Exception e) {
            erro("Não foi possível atualizar o status: " + e.getMessage());
        }
    }

    @FXML
    private void excluirPagamento() {
        Pagamento pagamento = tblPagamentos.getSelectionModel().getSelectedItem();
        if (pagamento == null) {
            aviso("Selecione um pagamento na tabela.");
            return;
        }
        String detalhe = "Confirma a exclusão do pagamento #" + pagamento.getId()
                + " no valor de " + MOEDA_BR.format(pagamento.getValor() != null ? pagamento.getValor() : BigDecimal.ZERO)
                + "?\nIsso removerá o registro do histórico financeiro do pedido.";
        if (!ValidacoesController.confirmar(detalhe)) {
            return;
        }
        try {
            pagamentoDAO.remover(pagamento.getId());
            pagamentoSelecionado = null;
            atualizarTelaComPedido(cbPagamentoPedido.getValue());
            notificar("Pagamento excluído.");
        } catch (Exception e) {
            erro("Não foi possível excluir o pagamento: " + e.getMessage());
        }
    }

    static void atualizarAtrasos(PagamentoDAO dao) {
        dao.atualizarAtrasosPendentes();
    }

    @FXML
    private void filtrarPagamentos() {
        atualizarTelaComPedido(cbPagamentoPedido.getValue());
    }

    @FXML
    private void carregarPagamentos() {
        cbFiltroStatusPagamento.setValue(null);
        cbFiltroStatusPagamento.getSelectionModel().clearSelection();
        atualizarTelaComPedido(cbPagamentoPedido.getValue());
    }

    @FXML
    private void limparFormulario() {
        pagamentoSelecionado = null;
        txtPagamentoValor.clear();
        if (txtParcelas != null) {
            txtParcelas.clear();
        }
        cbPagamentoPedido.setValue(null);
        cbPagamentoPedido.getSelectionModel().clearSelection();
        if (dpPagamentoVencimento != null) {
            dpPagamentoVencimento.setValue(null);
            dpPagamentoVencimento.getEditor().clear();
        }
        if (dpPagamentoRecebimento != null) {
            dpPagamentoRecebimento.setValue(null);
            dpPagamentoRecebimento.getEditor().clear();
        }
        if (cbFormaPagamento != null) {
            cbFormaPagamento.setValue(null);
            cbFormaPagamento.getSelectionModel().clearSelection();
        }
        cbPagamentoStatus.setValue(StatusPagamento.PENDENTE);
        tblPagamentos.getSelectionModel().clearSelection();
        atualizarTelaComPedido(null);
        notificar("Formulário de pagamento limpo.");
    }

    private int lerQuantidadeParcelas() {
        if (txtParcelas == null) {
            return 1;
        }
        String texto = txtParcelas.getText() != null ? txtParcelas.getText().trim() : "";
        if (texto.isEmpty()) {
            return 1;
        }
        try {
            int qtd = Integer.parseInt(texto);
            if (qtd < 1 || qtd > 120) {
                aviso("Informe uma quantidade de parcelas entre 1 e 120.");
                return -1;
            }
            return qtd;
        } catch (NumberFormatException e) {
            aviso("Quantidade de parcelas inválida. Exemplo: 3.");
            return -1;
        }
    }

    private StatusPagamento statusEfetivo(Pagamento p) {
        if (p == null) {
            return null;
        }
        if (p.getStatus() == StatusPagamento.PENDENTE
                && p.getDataVencimento() != null
                && p.getDataVencimento().isBefore(LocalDate.now())) {
            return StatusPagamento.ATRASADO;
        }
        return p.getStatus();
    }

    private void atualizarResumoStatus(boolean mostrar, List<Pagamento> listaPedido) {
        if (lblResumoStatus == null) {
            return;
        }
        if (!mostrar) {
            lblResumoStatus.setText("");
            lblResumoStatus.setVisible(false);
            lblResumoStatus.setManaged(false);
            return;
        }

        BigDecimal totalPago = BigDecimal.ZERO;
        BigDecimal totalPendente = BigDecimal.ZERO;
        BigDecimal totalAtrasado = BigDecimal.ZERO;

        for (Pagamento p : listaPedido) {
            BigDecimal v = p.getValor() != null ? p.getValor() : BigDecimal.ZERO;
            StatusPagamento st = statusEfetivo(p);
            if (st == StatusPagamento.PAGO) {
                totalPago = totalPago.add(v);
            } else if (st == StatusPagamento.ATRASADO) {
                totalAtrasado = totalAtrasado.add(v);
            } else {
                totalPendente = totalPendente.add(v);
            }
        }

        lblResumoStatus.setText(
                "Pagos: " + MOEDA_BR.format(totalPago)
                        + "  |  Pendentes: " + MOEDA_BR.format(totalPendente)
                        + "  |  Vencidos: " + MOEDA_BR.format(totalAtrasado)
        );
        lblResumoStatus.setVisible(true);
        lblResumoStatus.setManaged(true);
    }

    private BigDecimal lerValorPagamento() {
        try {
            String texto = txtPagamentoValor.getText().trim().replace(',', '.');
            if (texto.isEmpty()) {
                aviso("Informe um valor positivo com até duas casas decimais.");
                return null;
            }

            BigDecimal valor = new BigDecimal(texto);
            if (valor.signum() <= 0 || valor.scale() > 2 || valor.compareTo(new BigDecimal("9999999999.99")) > 0) {
                aviso("Informe um valor positivo com até duas casas decimais.");
                return null;
            }
            return valor;
        } catch (NumberFormatException e) {
            aviso("Valor inválido. Exemplo: 850,00.");
            return null;
        }
    }

    private boolean confirmarExcedenteParcelas(
            PedidoAposentadoria pedido,
            List<Pagamento> parcelasDoPedido,
            BigDecimal parcelaAtual,
            BigDecimal valorAnteriorMesmoPedido
    ) {
        BigDecimal honorarios = pedido.getValorHonorarios() != null
                ? pedido.getValorHonorarios()
                : BigDecimal.ZERO;

        if (honorarios.signum() <= 0) {
            return true;
        }

        BigDecimal totalParcelas = parcelasDoPedido.stream()
                .map(p -> p.getValor() != null ? p.getValor() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .subtract(valorAnteriorMesmoPedido);
        if (totalParcelas.signum() < 0) {
            totalParcelas = BigDecimal.ZERO;
        }

        BigDecimal previstoTotal = totalParcelas.add(parcelaAtual);
        if (previstoTotal.compareTo(honorarios) <= 0) {
            return true;
        }

        BigDecimal excedente = previstoTotal.subtract(honorarios);
        String msg = "O total das parcelas do pedido vai ultrapassar os honorários contratados.\n\n"
                + "Honorários: " + MOEDA_BR.format(honorarios) + "\n"
                + "Outras parcelas: " + MOEDA_BR.format(totalParcelas) + "\n"
                + "Parcela atual: " + MOEDA_BR.format(parcelaAtual) + "\n"
                + "Total previsto: " + MOEDA_BR.format(previstoTotal) + "\n"
                + "Excedente: " + MOEDA_BR.format(excedente) + "\n\n"
                + "Deseja salvar mesmo assim?";

        return ValidacoesController.confirmar(msg);
    }

    private void atualizarResumoPedido(PedidoAposentadoria pedido, List<Pagamento> parcelasDoPedido) {
        if (lblResumoPedido == null) {
            return;
        }
        if (pedido == null) {
            lblResumoPedido.setText("Selecione um pedido para consultar honorários, pago e saldo.");
            return;
        }

        BigDecimal honorarios = pedido.getValorHonorarios() != null
                ? pedido.getValorHonorarios()
                : BigDecimal.ZERO;

        BigDecimal totalPago = BigDecimal.ZERO;
        BigDecimal totalEmAberto = BigDecimal.ZERO;

        for (Pagamento p : parcelasDoPedido) {
            BigDecimal v = p.getValor() != null ? p.getValor() : BigDecimal.ZERO;
            if (statusEfetivo(p) == StatusPagamento.PAGO) {
                totalPago = totalPago.add(v);
            } else {
                totalEmAberto = totalEmAberto.add(v);
            }
        }

        BigDecimal saldoRestante = honorarios.subtract(totalPago);
        String infoSaldo = saldoRestante.signum() >= 0
                ? "Saldo a receber: " + MOEDA_BR.format(saldoRestante)
                : "Excedente: " + MOEDA_BR.format(saldoRestante.abs());

        lblResumoPedido.setText(
                "Honorários: " + MOEDA_BR.format(honorarios)
                        + "  |  Pago: " + MOEDA_BR.format(totalPago)
                        + "  |  Em aberto: " + MOEDA_BR.format(totalEmAberto)
                        + "  |  " + infoSaldo
        );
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