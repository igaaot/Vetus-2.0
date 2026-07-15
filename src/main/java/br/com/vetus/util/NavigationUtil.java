package br.com.vetus.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URL;

public class NavigationUtil {
    private static final Logger logger = LoggerFactory.getLogger(NavigationUtil.class);
    private static Stage stage;

    public static void setStage(Stage stage) {
        NavigationUtil.stage = stage;
    }

    public static Stage getStage() {
        return stage;
    }

    public static void navigate(String fxml) {
        try {
            URL resource = NavigationUtil.class.getResource("/br/com/vetus/view/" + fxml + ".fxml");
            if (resource == null) {
                throw new IOException("Recurso FXML nao encontrado: " + fxml);
            }
            Parent root = FXMLLoader.load(resource);
            Scene scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root);
                stage.setScene(scene);
            } else {
                stage.getScene().setRoot(root);
            }
            stage.sizeToScene();
            stage.centerOnScreen();
            logger.info("Navegou para: {}", fxml);
        } catch (Exception e) {
            logger.error("Erro ao navegar para {}: {}", fxml, e.getMessage(), e);
            AlertUtil.showError("Erro de Navega\u00e7\u00e3o", "N\u00e3o foi poss\u00edvel carregar a tela: " + fxml);
        }
    }
}
