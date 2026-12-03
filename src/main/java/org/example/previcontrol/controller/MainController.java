package org.example.previcontrol.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class MainController {

    @FXML private ClienteController clienteTabController;
    @FXML private AdvogadoController advogadoTabController;
    @FXML private PedidoController pedidoTabController;
    @FXML private PagamentoController pagamentoTabController;
    @FXML private RelatorioBackupController relatorioBackupTabController;

    @FXML private Label lblRodape;

    @FXML
    public void initialize() {
     Runnable atualizarReferencias = () -> {
        pedidoTabController.carregarDependencias();
        pagamentoTabController.carregarPedidosDisponiveis();
     };

   clienteTabController.configurar(this::setRodape, atualizarReferencias);
   advogadoTabController.configurar(this::setRodape, atualizarReferencias);
   pedidoTabController.configurar(this::setRodape, () ->
pagamentoTabController.carregarPedidosDisponiveis());
   pagamentoTabController.configurar(this::setRodape);
   relatorioBackupTabController.configurar(this::setRodape);
 }

    public void setRodape(String mensagem) {
      lblRodape.setText(mensagem);
    }
}
