package org.example.previcontrol.controller;

import java.net.URL;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class MainController {

    @FXML private ClienteController clienteTabController;
    @FXML private PedidoController pedidoTabController;
    @FXML private PagamentoController pagamentoTabController;
    @FXML private RelatorioBackupController relatorioBackupTabController;

    @FXML private Button btnMeuPerfil;
    @FXML private Label lblRodape;

    private Runnable atualizarReferencias;

    @FXML
    public void initialize() {
        atualizarReferencias = () -> {
            pedidoTabController.carregarDependencias();
            pagamentoTabController.carregarPedidosDisponiveis();
        };

        clienteTabController.configurar(this::setRodape, atualizarReferencias);
        pedidoTabController.configurar(this::setRodape, () ->
                pagamentoTabController.carregarPedidosDisponiveis());
        pagamentoTabController.configurar(this::setRodape);
        relatorioBackupTabController.configurar(this::setRodape);
    }

    @FXML
    private void abrirMeuPerfil() {
        try {
            URL fxmlUrl = getClass().getResource("/org/example/previcontrol/view/aba-advogados.fxml");
            if (fxmlUrl == null) {
                fxmlUrl = getClass().getResource("/org/example/previcontrol/view/aba-advogados.fxml");
            }
            if (fxmlUrl == null) {
                alertaErro("Arquivo aba-advogados.fxml não encontrado nos recursos.");
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            AdvogadoController perfilController = loader.getController();
            if (perfilController != null) {
                perfilController.configurar(this::setRodape, atualizarReferencias);
            }

            Stage modal = new Stage();
            modal.setTitle("PreviControl — Meu Perfil");
            modal.setScene(new Scene(root));
            modal.initModality(Modality.APPLICATION_MODAL);
            if (btnMeuPerfil != null && btnMeuPerfil.getScene() != null) {
                modal.initOwner(btnMeuPerfil.getScene().getWindow());
            }
            modal.showAndWait();
        } catch (Exception e) {
            alertaErro("Não foi possível abrir a tela de perfil: " + e.getMessage());
        }
    }

    public void setRodape(String mensagem) {
        lblRodape.setText(mensagem);
    }

    private void alertaErro(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Erro");
        a.showAndWait();
    }
}