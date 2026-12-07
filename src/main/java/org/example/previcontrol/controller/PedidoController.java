package org.example.previcontrol.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.previcontrol.dao.*;
import org.example.previcontrol.model.*;
import org.example.previcontrol.model.enums.*;

public class PedidoController {

    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final AdvogadoDAO advogadoDAO = new AdvogadoDAO();
    private final DocumentoDAO documentoDAO = new DocumentoDAO();

    private final ObservableList<PedidoAposentadoria> pedidosObs = FXCollections.observableArrayList();
    private PedidoAposentadoria pedidoSelecionado;
    private Advogado advogadoPerfilUnico;

    private Consumer<String> statusCallback;
    private Runnable onAlteradoCallback;

    @FXML private TextField txtPedidoProtocolo, txtPedidoHonorarios, txtPedidoDocsPendentes, txtNovoDocumento;
    @FXML private ComboBox<TipoAposentadoria> cbPedidoTipo;
    @FXML private ComboBox<SituacaoPedido> cbPedidoSituacao, cbFiltroSituacaoPedido;
    @FXML private ComboBox<Cliente> cbPedidoCliente;
    @FXML private ComboBox<Advogado> cbPedidoAdvogado;
    @FXML private ComboBox<Documento> cbPedidoDocumento;
    @FXML private DatePicker dpPedidoAbertura;
    @FXML private TableView<PedidoAposentadoria> tblPedidos;
    @FXML private TableColumn<PedidoAposentadoria, String> colPedidoId, colPedidoProtocolo,
            colPedidoCliente, colPedidoAdvogado, colPedidoTipo, colPedidoSituacao, colPedidoHonorarios;

    @FXML
    public void initialize() {
        tblPedidos.setItems(pedidosObs);
        colPedidoId.setCellValueFactory(p -> new SimpleStringProperty(String.valueOf(p.getValue().getId())));
        colPedidoProtocolo.setCellValueFactory(p -> new SimpleStringProperty(nvl(p.getValue().getProtocolo())));
        colPedidoCliente.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getCliente() != null ? p.getValue().getCliente().getNome() : ""));
        colPedidoAdvogado.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getAdvogado() != null ? p.getValue().getAdvogado().getNome() : "-"));
        colPedidoTipo.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getTipo() != null ? p.getValue().getTipo().getDescricao() : ""));
        colPedidoSituacao.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getSituacao() != null ? p.getValue().getSituacao().getDescricao() : ""));
        colPedidoHonorarios.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().getValorHonorarios() != null ? p.getValue().getValorHonorarios().toPlainString() : "0.00"));

        cbPedidoTipo.setItems(FXCollections.observableArrayList(TipoAposentadoria.values()));
        cbPedidoTipo.getSelectionModel().selectFirst();

        cbPedidoSituacao.setItems(FXCollections.observableArrayList(SituacaoPedido.values()));
        cbPedidoSituacao.getSelectionModel().selectFirst();

        cbFiltroSituacaoPedido.setItems(FXCollections.observableArrayList(SituacaoPedido.values()));
        cbFiltroSituacaoPedido.getSelectionModel().clearSelection();

        dpPedidoAbertura.setValue(LocalDate.now());

        tblPedidos.getSelectionModel().selectedItemProperty().addListener((obs, oldV, p) -> {
            pedidoSelecionado = p;
            if (p != null) {
                txtPedidoProtocolo.setText(nvl(p.getProtocolo()));
                txtPedidoHonorarios.setText(p.getValorHonorarios() == null ? "" : p.getValorHonorarios().toPlainString());
                txtPedidoDocsPendentes.setText(nvl(p.getDocumentosPendentes()));
                cbPedidoTipo.setValue(p.getTipo());
                cbPedidoSituacao.setValue(p.getSituacao());
                selecionarClienteNaCombo(p.getCliente());
                cbPedidoAdvogado.setValue(p.getAdvogado() != null ? p.getAdvogado() : obterOuAtualizarAdvogadoUnico());
                dpPedidoAbertura.setValue(p.getDataAbertura());
                cbPedidoDocumento.getSelectionModel().clearSelection();
            }
        });

        carregarDependencias();
        carregarPedidos();
    }

    public void configurar(Consumer<String> statusCallback, Runnable onAlteradoCallback) {
        this.statusCallback = statusCallback;
        this.onAlteradoCallback = onAlteradoCallback;
    }

    public void carregarDependencias() {
        Cliente clienteAtual = cbPedidoCliente.getValue();
        List<Cliente> clientes = clienteDAO.listarTodos();
        cbPedidoCliente.setItems(FXCollections.observableArrayList(clientes));
        if (clienteAtual != null) {
            selecionarClienteNaCombo(clienteAtual);
        }

        advogadoPerfilUnico = advogadoDAO.buscarOuCriarPerfilUnico();
        cbPedidoAdvogado.setItems(FXCollections.observableArrayList(List.of(advogadoPerfilUnico)));
        cbPedidoAdvogado.setValue(advogadoPerfilUnico);

        Documento docAtual = cbPedidoDocumento.getValue();
        List<Documento> docs = documentoDAO.listarTodos();
        cbPedidoDocumento.setItems(FXCollections.observableArrayList(docs));
        if (docAtual != null) {
            selecionarDocumentoNaCombo(docAtual);
        }
    }

    public List<PedidoAposentadoria> listarTodos() {
        return pedidoDAO.listarComDetalhes();
    }

    @FXML
    private void adicionarDocumento() {
        String nomeDoc = txtNovoDocumento.getText() == null ? "" : txtNovoDocumento.getText().trim();
        if (nomeDoc.isEmpty()) {
            alertaAviso("Informe o nome do documento.");
            return;
        }
        try {
            Documento doc = new Documento(nomeDoc, "Documento previdenciário");
            documentoDAO.salvar(doc);
            txtNovoDocumento.clear();
            carregarDependencias();
            selecionarDocumentoNaCombo(doc);
            notificarStatus("Documento cadastrado.");
        } catch (Exception e) {
            alertaErro("Erro ao salvar documento: " + e.getMessage());
        }
    }

    @FXML
    private void salvarPedido() {
        try {
            Cliente cliente = cbPedidoCliente.getValue();
            TipoAposentadoria tipo = cbPedidoTipo.getValue();
            SituacaoPedido situacao = cbPedidoSituacao.getValue();
            LocalDate abertura = lerDataAbertura();

            if (cliente == null || tipo == null || situacao == null || abertura == null) {
                alertaAviso("Selecione Cliente, Tipo, Situação e Data de Abertura.");
                return;
            }

            BigDecimal honorarios = BigDecimal.ZERO;
            String textoHonorarios = txtPedidoHonorarios.getText() == null ? "" : txtPedidoHonorarios.getText().trim();
            if (!textoHonorarios.isEmpty()) {
                honorarios = new BigDecimal(textoHonorarios.replace(",", "."));
            }

            String protocoloTexto = txtPedidoProtocolo.getText() == null ? "" : txtPedidoProtocolo.getText().trim();
            String protocolo = protocoloTexto.isEmpty() ? null : protocoloTexto;

            if (honorarios.signum() < 0
                    || honorarios.scale() > 2
                    || honorarios.compareTo(new BigDecimal("9999999999.99")) > 0) {
                alertaAviso("Honorários inválidos. Informe valor não negativo com até duas casas decimais.");
                return;
            }

            if (abertura.isAfter(LocalDate.now())) {
                alertaAviso("A data de abertura não pode estar no futuro.");
                return;
            }

            boolean novo = pedidoSelecionado == null;
            PedidoAposentadoria pedido = novo ? new PedidoAposentadoria() : pedidoSelecionado;

            List<PedidoAposentadoria> existentes = pedidoDAO.listarComDetalhes();

            if (protocolo != null) {
                boolean protocoloDuplicado = existentes.stream()
                        .anyMatch(p -> protocolo.equalsIgnoreCase(nvl(p.getProtocolo()).trim())
                                && (novo || !Objects.equals(p.getId(), pedido.getId())));
                if (protocoloDuplicado) {
                    alertaAviso("Já existe um pedido cadastrado com o protocolo \"" + protocolo + "\".");
                    return;
                }
            }

            boolean duplicadoAtivo = existentes.stream()
                    .anyMatch(p -> p.getCliente() != null
                            && Objects.equals(p.getCliente().getId(), cliente.getId())
                            && p.getTipo() == tipo
                            && p.getSituacao() != SituacaoPedido.CONCLUIDO
                            && (novo || !Objects.equals(p.getId(), pedido.getId())));

            if (duplicadoAtivo) {
                boolean confirmar = ValidacoesController.confirmar(
                        "Já existe um pedido de \"" + tipo.getDescricao() + "\" em aberto para este cliente. Deseja salvar mesmo assim?"
                );
                if (!confirmar) {
                    return;
                }
            }

            Advogado advogadoResponsavel = obterOuAtualizarAdvogadoUnico();

            pedido.setProtocolo(protocolo);
            pedido.setTipo(tipo);
            pedido.setSituacao(situacao);
            pedido.setDataAbertura(abertura);
            pedido.setValorHonorarios(honorarios);
            pedido.setDocumentosPendentes(txtPedidoDocsPendentes.getText() == null ? "" : txtPedidoDocsPendentes.getText().trim());
            pedido.setCliente(cliente);
            pedido.setAdvogado(advogadoResponsavel);

            Documento doc = cbPedidoDocumento.getValue();
            if (doc != null && pedido.getDocumentos().stream()
                    .noneMatch(d -> Objects.equals(d.getId(), doc.getId()))) {
                pedido.getDocumentos().add(doc);
            }

            if (novo) {
                pedidoDAO.salvar(pedido);
            } else {
                pedidoDAO.atualizar(pedido);
            }

            limparPedido();
            carregarPedidos();
            if (onAlteradoCallback != null) {
                onAlteradoCallback.run();
            }
            notificarStatus("Pedido salvo com sucesso.");
        } catch (NumberFormatException e) {
            alertaAviso("Valor de honorários inválido. Use números, ex.: 2500.00");
        } catch (Exception e) {
            alertaErro("Erro ao salvar pedido: " + e.getMessage());
        }
    }

    private LocalDate lerDataAbertura() {
        LocalDate valor = dpPedidoAbertura.getValue();
        if (valor != null) {
            return valor;
        }

        String texto = dpPedidoAbertura.getEditor().getText();
        if (texto == null || texto.isBlank()) {
            return null;
        }

        texto = texto.trim();
        for (String pattern : List.of("dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd")) {
            try {
                LocalDate parsed = LocalDate.parse(texto, DateTimeFormatter.ofPattern(pattern));
                dpPedidoAbertura.setValue(parsed);
                return parsed;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    @FXML
    private void excluirPedido() {
        if (pedidoSelecionado == null) {
            alertaAviso("Selecione um pedido na tabela para excluir.");
            return;
        }
        try {
            if (!ValidacoesController.confirmar("Confirma a exclusão deste pedido?")) return;
            pedidoDAO.remover(pedidoSelecionado.getId());
            limparPedido();
            carregarPedidos();
            if (onAlteradoCallback != null) onAlteradoCallback.run();
            notificarStatus("Pedido excluído.");
        } catch (Exception e) {
            alertaErro("Não foi possível excluir o pedido (verifique se há pagamentos vinculados).");
        }
    }

    @FXML
    private void limparPedido() {
        pedidoSelecionado = null;
        txtPedidoProtocolo.clear();
        txtPedidoHonorarios.clear();
        txtPedidoDocsPendentes.clear();

        cbPedidoCliente.setValue(null);
        cbPedidoCliente.getSelectionModel().clearSelection();

        Advogado advogadoUnico = obterOuAtualizarAdvogadoUnico();
        cbPedidoAdvogado.setItems(FXCollections.observableArrayList(List.of(advogadoUnico)));
        cbPedidoAdvogado.setValue(advogadoUnico);

        cbPedidoDocumento.setValue(null);
        cbPedidoDocumento.getSelectionModel().clearSelection();

        cbPedidoTipo.getSelectionModel().selectFirst();
        cbPedidoSituacao.getSelectionModel().selectFirst();

        dpPedidoAbertura.setValue(LocalDate.now());
        dpPedidoAbertura.getEditor().clear();
        tblPedidos.getSelectionModel().clearSelection();
    }

    @FXML
    private void filtrarPedidos() {
        SituacaoPedido sit = cbFiltroSituacaoPedido.getValue();
        if (sit != null) {
            pedidosObs.setAll(pedidoDAO.listarComDetalhes().stream()
                    .filter(p -> p.getSituacao() == sit)
                    .toList());
        } else {
            carregarPedidos();
        }
    }

    @FXML
    private void mostrarTodosPedidos() {
        cbFiltroSituacaoPedido.setValue(null);
        cbFiltroSituacaoPedido.getSelectionModel().clearSelection();
        carregarPedidos();
    }

    @FXML
    private void carregarPedidos() {
        pedidosObs.setAll(pedidoDAO.listarComDetalhes());
    }

    private Advogado obterOuAtualizarAdvogadoUnico() {
        advogadoPerfilUnico = advogadoDAO.buscarOuCriarPerfilUnico();
        return advogadoPerfilUnico;
    }

    private void selecionarClienteNaCombo(Cliente alvo) {
        if (alvo == null) {
            cbPedidoCliente.setValue(null);
            return;
        }
        cbPedidoCliente.getItems().stream()
                .filter(c -> Objects.equals(c.getId(), alvo.getId()))
                .findFirst()
                .ifPresentOrElse(cbPedidoCliente::setValue, () -> cbPedidoCliente.setValue(alvo));
    }

    private void selecionarDocumentoNaCombo(Documento alvo) {
        if (alvo == null) {
            cbPedidoDocumento.setValue(null);
            return;
        }
        cbPedidoDocumento.getItems().stream()
                .filter(d -> Objects.equals(d.getId(), alvo.getId()))
                .findFirst()
                .ifPresentOrElse(cbPedidoDocumento::setValue, () -> cbPedidoDocumento.setValue(alvo));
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