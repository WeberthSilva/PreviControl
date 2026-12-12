package org.example.previcontrol.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.previcontrol.dao.JpaUtil;

import java.io.IOException;
import java.net.URL;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        URL fxmlUrl = HelloApplication.class.getResource("/org/example/previcontrol/view/main-view.fxml");
        if (fxmlUrl == null) {
            throw new IllegalStateException("Não foi possível encontrar /org/example/previcontrol/view/main-view.fxml");
        }

        FXMLLoader fxmlLoader = new FXMLLoader(fxmlUrl);
        Scene scene = new Scene(fxmlLoader.load(), 1080, 700);

        URL cssUrl = HelloApplication.class.getResource("/org/example/previcontrol/view/style.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setTitle("PreviControl - Gestão Previdenciária");
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        JpaUtil.close();
    }
}