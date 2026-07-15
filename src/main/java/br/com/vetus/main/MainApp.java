package br.com.vetus.main;

import br.com.vetus.util.DataInitializer;
import br.com.vetus.util.NavigationUtil;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Taskbar;
import java.awt.Toolkit;
import java.net.URL;

public class MainApp extends Application {
    private static final Logger logger = LoggerFactory.getLogger(MainApp.class);
    private static final String ICONE_APP_PATH = "/br/com/vetus/view/assets/app-icon.png";

    static {
        // Avoid Windows HiDPI input/render desync that can make table row hitboxes
        // differ from what is visually rendered on screen.
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            System.setProperty("prism.allowhidpi", "false");
        }
    }

    @Override
    public void start(Stage primaryStage) {
        // Inicializar dados de teste no banco H2 em memoria
        DataInitializer.initialize();

        NavigationUtil.setStage(primaryStage);
        primaryStage.setTitle("Vetus - Gestao de ILPI");
        aplicarIconeAplicacao(primaryStage);
        NavigationUtil.navigate("login");
        primaryStage.show();
    }

    private void aplicarIconeAplicacao(Stage primaryStage) {
        URL iconUrl = MainApp.class.getResource(ICONE_APP_PATH);
        if (iconUrl == null) {
            logger.warn("Icone da aplicacao nao encontrado em {}", ICONE_APP_PATH);
            return;
        }

        try {
            java.awt.Image awtImage = Toolkit.getDefaultToolkit().getImage(iconUrl);
            primaryStage.getIcons().setAll(new Image(iconUrl.toExternalForm()));

            if (Taskbar.isTaskbarSupported()) {
                Taskbar.getTaskbar().setIconImage(awtImage);
            }
        } catch (Exception e) {
            logger.warn("Nao foi possivel aplicar o icone da aplicacao: {}", e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
