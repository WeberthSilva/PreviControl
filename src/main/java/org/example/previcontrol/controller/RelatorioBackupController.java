package org.example.previcontrol.controller;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.FileChooser;
import org.example.previcontrol.dao.BackupUtil;
import org.example.previcontrol.dao.PagamentoDAO;
import org.example.previcontrol.dao.PedidoDAO;
import org.example.previcontrol.model.Cliente;
import org.example.previcontrol.model.Pagamento;
import org.example.previcontrol.model.PedidoAposentadoria;
import org.example.previcontrol.model.enums.SituacaoPedido;
import org.example.previcontrol.model.enums.StatusPagamento;

public class RelatorioBackupController {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MOEDA_BR = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final PagamentoDAO pagamentoDAO = new PagamentoDAO();
    private Consumer<String> statusCallback;
    private Path ultimoBackupGerado;

    @FXML private ComboBox<SituacaoPedido> cbRelatorioSituacao;
    @FXML private ComboBox<StatusPagamento> cbRelatorioStatus;
    @FXML private DatePicker dpRelatorioInicio;
    @FXML private DatePicker dpRelatorioFim;
    @FXML private ComboBox<Cliente> cbRelatorioCliente;
    @FXML private ComboBox<String> cbTipoDataRelatorio;
    @FXML private Button btnRestaurarBackup;
    @FXML private TextArea txtAreaRelatorio;
    @FXML private Label lblBackupStatus;

    @FXML
    public void initialize() {
        cbRelatorioSituacao.setItems(FXCollections.observableArrayList(SituacaoPedido.values()));
        cbRelatorioSituacao.getSelectionModel().selectFirst();

        cbRelatorioStatus.setItems(FXCollections.observableArrayList(StatusPagamento.values()));
        cbRelatorioStatus.getSelectionModel().selectFirst();

        if (cbTipoDataRelatorio != null) {
            cbTipoDataRelatorio.setItems(FXCollections.observableArrayList(
                    "Data de Pagamento",
                    "Data de Vencimento"
            ));
            cbTipoDataRelatorio.getSelectionModel().selectFirst();
        }

        carregarClientesFiltro();
    }

    public void configurar(Consumer<String> statusCallback) {
        this.statusCallback = statusCallback;
    }

    public void carregarClientesFiltro() {
        if (cbRelatorioCliente == null) {
            return;
        }
        Map<Long, Cliente> unicos = new LinkedHashMap<>();
        for (PedidoAposentadoria p : pedidoDAO.listarComDetalhes()) {
            if (p.getCliente() != null && p.getCliente().getId() != null) {
                unicos.putIfAbsent(p.getCliente().getId(), p.getCliente());
            }
        }
        List<Cliente> ordenados = unicos.values().stream()
                .sorted(Comparator.comparing(
                        c -> c.getNome() != null ? c.getNome() : "",
                        String.CASE_INSENSITIVE_ORDER
                ))
                .toList();
        cbRelatorioCliente.setItems(FXCollections.observableArrayList(ordenados));
    }

    @FXML
    private void limparFiltrosRelatorio() {
        if (dpRelatorioInicio != null) {
            dpRelatorioInicio.setValue(null);
            dpRelatorioInicio.getEditor().clear();
        }
        if (dpRelatorioFim != null) {
            dpRelatorioFim.setValue(null);
            dpRelatorioFim.getEditor().clear();
        }
        if (cbRelatorioCliente != null) {
            cbRelatorioCliente.setValue(null);
            cbRelatorioCliente.getSelectionModel().clearSelection();
        }
        if (cbTipoDataRelatorio != null) {
            cbTipoDataRelatorio.getSelectionModel().selectFirst();
        }
        txtAreaRelatorio.clear();
    }

    @FXML
    private void copiarRelatorio() {
        if (txtAreaRelatorio.getText() == null || txtAreaRelatorio.getText().isBlank()) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(txtAreaRelatorio.getText());
        Clipboard.getSystemClipboard().setContent(content);
        if (statusCallback != null) {
            statusCallback.accept("Relatório copiado para a área de transferência.");
        }
    }

    @FXML
    private void gerarRelatorioPedidos() {
        SituacaoPedido sit = cbRelatorioSituacao.getValue();
        if (sit == null) {
            return;
        }
        List<PedidoAposentadoria> lista = pedidoDAO.relatorioPorSituacao(sit);

        StringBuilder sb = new StringBuilder();
        sb.append("=== RELATÓRIO JPQL: PEDIDOS COM SITUAÇÃO = ").append(sit.getDescricao()).append(" ===\n");
        sb.append("Total de pedidos encontrados: ").append(lista.size()).append("\n\n");

        BigDecimal somaHonorarios = BigDecimal.ZERO;
        for (PedidoAposentadoria p : lista) {
            BigDecimal h = p.getValorHonorarios() != null ? p.getValorHonorarios() : BigDecimal.ZERO;
            somaHonorarios = somaHonorarios.add(h);
            sb.append("- ").append(p)
                    .append(" | Cliente: ").append(p.getCliente() != null ? p.getCliente().getNome() : "-")
                    .append(" | Tipo: ").append(p.getTipo() != null ? p.getTipo().getDescricao() : "-")
                    .append(" | Honorários: ").append(MOEDA_BR.format(h)).append("\n");
        }
        sb.append("\nTotal de honorários nesse filtro: ").append(MOEDA_BR.format(somaHonorarios));
        txtAreaRelatorio.setText(sb.toString());
    }

    @FXML
    private void gerarRelatorioPagamentos() {
        StatusPagamento st = cbRelatorioStatus.getValue();
        if (st == null) {
            return;
        }
        PagamentoController.atualizarAtrasos(pagamentoDAO);
        List<Pagamento> lista = pagamentoDAO.relatorioPorStatus(st);

        StringBuilder sb = new StringBuilder();
        sb.append("=== RELATÓRIO JPQL: PAGAMENTOS COM STATUS = ").append(st.getDescricao()).append(" ===\n");
        sb.append("Total de registros encontrados: ").append(lista.size()).append("\n\n");

        BigDecimal somaValores = BigDecimal.ZERO;
        for (Pagamento pg : lista) {
            BigDecimal v = pg.getValor() != null ? pg.getValor() : BigDecimal.ZERO;
            somaValores = somaValores.add(v);
            String clienteNome = (pg.getPedido() != null && pg.getPedido().getCliente() != null)
                    ? pg.getPedido().getCliente().getNome() : "-";
            String vencStr = pg.getDataVencimento() != null ? pg.getDataVencimento().format(DATA_BR) : "-";
            sb.append("- ID #").append(pg.getId())
                    .append(" | Cliente: ").append(clienteNome)
                    .append(" | Vencimento: ").append(vencStr)
                    .append(" | Valor: ").append(MOEDA_BR.format(v)).append("\n");
        }
        sb.append("\nValor total nesse status: ").append(MOEDA_BR.format(somaValores));
        txtAreaRelatorio.setText(sb.toString());
    }

    @FXML
    private void gerarRelatorioPeriodo() {
        LocalDate inicio = dpRelatorioInicio != null ? dpRelatorioInicio.getValue() : null;
        LocalDate fim = dpRelatorioFim != null ? dpRelatorioFim.getValue() : null;
        Cliente cliente = cbRelatorioCliente != null ? cbRelatorioCliente.getValue() : null;
        boolean porVencimento = cbTipoDataRelatorio != null
                && "Data de Vencimento".equals(cbTipoDataRelatorio.getValue());

        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            Alert aviso = new Alert(
                    Alert.AlertType.WARNING,
                    "A data final não pode ser anterior à data inicial.",
                    ButtonType.OK
            );
            aviso.setHeaderText("Período inválido");
            aviso.showAndWait();
            return;
        }

        PagamentoController.atualizarAtrasos(pagamentoDAO);
        Long clienteId = cliente != null ? cliente.getId() : null;
        List<Pagamento> base = pagamentoDAO.listarRecebimentosPorPeriodoECliente(null, null, clienteId);

        List<Pagamento> filtrados = base.stream()
                .filter(pg -> {
                    LocalDate dataRef = porVencimento ? pg.getDataVencimento() : pg.getDataPagamento();
                    if (!porVencimento && pg.getStatus() != StatusPagamento.PAGO) {
                        return false;
                    }
                    if (inicio != null && (dataRef == null || dataRef.isBefore(inicio))) {
                        return false;
                    }
                    if (fim != null && (dataRef == null || dataRef.isAfter(fim))) {
                        return false;
                    }
                    return true;
                })
                .toList();

        BigDecimal totalGeral = BigDecimal.ZERO;
        StringBuilder sb = new StringBuilder();
        sb.append("=== RELATÓRIO POR PERÍODO (")
                .append(porVencimento ? "VENCIMENTO" : "RECEBIMENTO")
                .append(") ===\n");
        sb.append("Período: ")
                .append(inicio != null ? inicio.format(DATA_BR) : "Início")
                .append(" até ")
                .append(fim != null ? fim.format(DATA_BR) : "Fim")
                .append(" | Cliente: ").append(cliente != null ? cliente.getNome() : "Todos")
                .append("\nRegistros: ").append(filtrados.size()).append("\n\n");

        for (Pagamento pg : filtrados) {
            BigDecimal valor = pg.getValor() != null ? pg.getValor() : BigDecimal.ZERO;
            totalGeral = totalGeral.add(valor);

            LocalDate dataRef = porVencimento ? pg.getDataVencimento() : pg.getDataPagamento();
            String dataStr = dataRef != null ? dataRef.format(DATA_BR) : "-";
            String cliNome = (pg.getPedido() != null && pg.getPedido().getCliente() != null)
                    ? pg.getPedido().getCliente().getNome() : "-";
            String statusDesc = pg.getStatus() != null ? pg.getStatus().getDescricao() : "-";
            String formaDesc = pg.getFormaPagamento() != null ? pg.getFormaPagamento().getDescricao() : "-";

            sb.append("- ID #").append(pg.getId())
                    .append(" | Data: ").append(dataStr)
                    .append(" | Cliente: ").append(cliNome)
                    .append(" | Status: ").append(statusDesc)
                    .append(" | Forma: ").append(formaDesc)
                    .append(" | Valor: ").append(MOEDA_BR.format(valor))
                    .append("\n");
        }

        sb.append("\nTotal no filtro: ").append(MOEDA_BR.format(totalGeral));
        txtAreaRelatorio.setText(sb.toString());
    }

    @FXML
    private void gerarRelatorioAtrasados() {
        PagamentoController.atualizarAtrasos(pagamentoDAO);
        Cliente clienteFiltro = cbRelatorioCliente != null ? cbRelatorioCliente.getValue() : null;
        List<Pagamento> atrasados = pagamentoDAO.relatorioPorStatus(StatusPagamento.ATRASADO).stream()
                .filter(pg -> clienteFiltro == null
                        || (pg.getPedido() != null
                        && pg.getPedido().getCliente() != null
                        && clienteFiltro.getId().equals(pg.getPedido().getCliente().getId())))
                .toList();

        BigDecimal totalAtrasado = BigDecimal.ZERO;
        LocalDate hoje = LocalDate.now();

        StringBuilder sb = new StringBuilder();
        sb.append("=== RELATÓRIO: CLIENTES / PAGAMENTOS ATRASADOS ===\n");
        sb.append("Cliente filtro: ").append(clienteFiltro != null ? clienteFiltro.getNome() : "Todos").append("\n");
        sb.append("Quantidade de parcelas/pagamentos atrasados: ").append(atrasados.size()).append("\n\n");

        for (Pagamento pg : atrasados) {
            BigDecimal valor = pg.getValor() != null ? pg.getValor() : BigDecimal.ZERO;
            totalAtrasado = totalAtrasado.add(valor);

            String clienteNome = (pg.getPedido() != null && pg.getPedido().getCliente() != null)
                    ? pg.getPedido().getCliente().getNome() : "-";
            String pedidoDesc = pg.getPedido() != null ? pg.getPedido().toString() : "-";
            long diasAtraso = (pg.getDataVencimento() != null && pg.getDataVencimento().isBefore(hoje))
                    ? ChronoUnit.DAYS.between(pg.getDataVencimento(), hoje) : 0;
            String vencStr = pg.getDataVencimento() != null ? pg.getDataVencimento().format(DATA_BR) : "-";

            sb.append("- Cliente: ").append(clienteNome)
                    .append(" | Pedido: ").append(pedidoDesc)
                    .append(" | Venc.: ").append(vencStr)
                    .append(" (").append(diasAtraso).append(" dia(s) de atraso)")
                    .append(" | Valor: ").append(MOEDA_BR.format(valor))
                    .append("\n");
        }

        sb.append("\nTotal em atraso: ").append(MOEDA_BR.format(totalAtrasado));
        txtAreaRelatorio.setText(sb.toString());
    }

    @FXML
    private void gerarRelatorioDocumentosPendentes() {
        Cliente clienteFiltro = cbRelatorioCliente != null ? cbRelatorioCliente.getValue() : null;
        List<PedidoAposentadoria> comPendencia = pedidoDAO.listarComDocumentosPendentes().stream()
                .filter(p -> clienteFiltro == null
                        || (p.getCliente() != null && clienteFiltro.getId().equals(p.getCliente().getId())))
                .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("=== RELATÓRIO: PEDIDOS COM DOCUMENTOS PENDENTES ===\n");
        sb.append("Cliente filtro: ").append(clienteFiltro != null ? clienteFiltro.getNome() : "Todos").append("\n");
        sb.append("Total de pedidos com pendência documental: ").append(comPendencia.size()).append("\n\n");

        for (PedidoAposentadoria p : comPendencia) {
            String clienteNome = p.getCliente() != null ? p.getCliente().getNome() : "-";
            String advogadoNome = p.getAdvogado() != null ? p.getAdvogado().getNome() : "Sem advogado";
            String sitDesc = p.getSituacao() != null ? p.getSituacao().getDescricao() : "-";
            String pendencias = p.getDocumentosPendentes() != null ? p.getDocumentosPendentes().trim() : "";

            sb.append("- Cliente: ").append(clienteNome)
                    .append(" | Pedido: ").append(p)
                    .append(" | Situação: ").append(sitDesc)
                    .append(" | Advogado: ").append(advogadoNome)
                    .append("\n  Documentos pendentes: ").append(pendencias)
                    .append("\n");
        }

        txtAreaRelatorio.setText(sb.toString());
    }

    @FXML
    private void fazerBackup() {
        try {
            Path destino = BackupUtil.realizarBackup();
            ultimoBackupGerado = destino;
            lblBackupStatus.setText("Backup salvo em: " + destino);
            if (statusCallback != null) {
                statusCallback.accept("Backup realizado com sucesso.");
            }
        } catch (Exception e) {
            Alert a = new Alert(Alert.AlertType.ERROR, "Falha ao realizar backup: " + e.getMessage(), ButtonType.OK);
            a.setHeaderText("Erro");
            a.showAndWait();
        }
    }

    @FXML
    private void restaurarBackup() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Selecionar Arquivo de Backup");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Arquivos de Backup SQL (*.sql, *.backup, *.dump)", "*.sql", "*.backup", "*.dump"),
                new FileChooser.ExtensionFilter("Todos os arquivos", "*.*")
        );
        if (ultimoBackupGerado != null
                && ultimoBackupGerado.getParent() != null
                && ultimoBackupGerado.getParent().toFile().isDirectory()) {
            chooser.setInitialDirectory(ultimoBackupGerado.getParent().toFile());
        }

        File arquivo = chooser.showOpenDialog(
                btnRestaurarBackup != null && btnRestaurarBackup.getScene() != null
                        ? btnRestaurarBackup.getScene().getWindow()
                        : null
        );
        if (arquivo == null) {
            return;
        }

        Alert confirmacao = new Alert(
                Alert.AlertType.CONFIRMATION,
                "A restauração substituirá os dados atuais do banco pelo arquivo selecionado:\n"
                        + arquivo.getName() + "\n\nDeseja continuar?",
                ButtonType.YES,
                ButtonType.NO
        );
        confirmacao.setHeaderText("Confirmar Restauração de Backup");
        if (confirmacao.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }

        try {
            BackupUtil.restaurarBackup(arquivo.toPath());
            lblBackupStatus.setText("Backup restaurado a partir de: " + arquivo.getName());
            carregarClientesFiltro();
            if (statusCallback != null) {
                statusCallback.accept("Backup restaurado com sucesso.");
            }
        } catch (Exception e) {
            Alert a = new Alert(Alert.AlertType.ERROR, "Falha ao restaurar backup: " + e.getMessage(), ButtonType.OK);
            a.setHeaderText("Erro");
            a.showAndWait();
        }
    }
}