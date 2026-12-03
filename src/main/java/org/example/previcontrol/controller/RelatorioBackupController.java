package org.example.previcontrol.controller;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.previcontrol.dao.BackupUtil;
import org.example.previcontrol.dao.PagamentoDAO;
import org.example.previcontrol.dao.PedidoDAO;
import org.example.previcontrol.model.Pagamento;
import org.example.previcontrol.model.PedidoAposentadoria;
import org.example.previcontrol.model.enums.SituacaoPedido;
import org.example.previcontrol.model.enums.StatusPagamento;

public class RelatorioBackupController {

 private final PedidoDAO pedidoDAO = new PedidoDAO();
 private final PagamentoDAO pagamentoDAO = new PagamentoDAO();
 private Consumer<String> statusCallback;

 @FXML private ComboBox<SituacaoPedido> cbRelatorioSituacao;
 @FXML private ComboBox<StatusPagamento> cbRelatorioStatus;
 @FXML private TextArea txtAreaRelatorio;
 @FXML private Label lblBackupStatus;

 @FXML
 public void initialize() {

cbRelatorioSituacao.setItems(FXCollections.observableArrayList(SituacaoPedido.values()));
    cbRelatorioSituacao.getSelectionModel().selectFirst();



cbRelatorioStatus.setItems(FXCollections.observableArrayList(StatusPagamento.values()));
    cbRelatorioStatus.getSelectionModel().selectFirst();

 }

 public void configurar(Consumer<String> statusCallback) {
   this.statusCallback = statusCallback;
 }

 @FXML
 private void gerarRelatorioPedidos() {
   SituacaoPedido sit = cbRelatorioSituacao.getValue();
   if (sit == null) return;
   List<PedidoAposentadoria> lista = pedidoDAO.relatorioPorSituacao(sit);

    StringBuilder sb = new StringBuilder();
    sb.append("=== RELATÓRIO JPQL: PEDIDOS COM SITUAÇÃO = ").append(sit.getDescricao()).append(" ===\n");
    sb.append("Total de pedidos encontrados: ").append(lista.size()).append("\n\n");

     BigDecimal somaHonorarios = BigDecimal.ZERO;
     for (PedidoAposentadoria p : lista) {
       BigDecimal h = p.getValorHonorarios() != null ? p.getValorHonorarios() :
BigDecimal.ZERO;
       somaHonorarios = somaHonorarios.add(h);
       sb.append("- ").append(p)
           .append(" | Cliente: ").append(p.getCliente().getNome())
           .append(" | Tipo: ").append(p.getTipo().getDescricao())
           .append(" | Honorários: R$ ").append(h.toPlainString()).append("\n");
     }
     sb.append("\nTotal de honorários nesse filtro: R$ ").append(somaHonorarios.toPlainString());
     txtAreaRelatorio.setText(sb.toString());
   }

 @FXML
 private void gerarRelatorioPagamentos() {
   StatusPagamento st = cbRelatorioStatus.getValue();
   if (st == null) return;
   PagamentoController.atualizarAtrasos(pagamentoDAO);
   List<Pagamento> lista = pagamentoDAO.relatorioPorStatus(st);

     StringBuilder sb = new StringBuilder();
     sb.append("=== RELATÓRIO JPQL: PAGAMENTOS COM STATUS =  ").append(st.getDescricao()).append(" ===\n");
    sb.append("Total de registros encontrados: ").append(lista.size()).append("\n\n");

     BigDecimal somaValores = BigDecimal.ZERO;
     for (Pagamento pg : lista) {
       somaValores = somaValores.add(pg.getValor());
       sb.append("- ID #").append(pg.getId())
           .append(" | Cliente: ").append(pg.getPedido().getCliente().getNome())
           .append(" | Vencimento: ").append(pg.getDataVencimento())
           .append(" | Valor: R$ ").append(pg.getValor().toPlainString()).append("\n");
     }
     sb.append("\nValor total nesse status: R$ ").append(somaValores.toPlainString());
     txtAreaRelatorio.setText(sb.toString());
   }

  @FXML
  private void fazerBackup() {
    try {
       Path destino = BackupUtil.realizarBackup();
       lblBackupStatus.setText("Backup salvo em: " + destino);
       if (statusCallback != null) statusCallback.accept("Backup realizado com sucesso.");
    } catch (Exception e) {
       Alert a = new Alert(Alert.AlertType.ERROR, "Falha ao realizar backup: " +
e.getMessage(), ButtonType.OK);
       a.setHeaderText("Erro");
       a.showAndWait();
    }
  }
}
