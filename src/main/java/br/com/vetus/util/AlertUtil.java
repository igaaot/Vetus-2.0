package br.com.vetus.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Optional;

public class AlertUtil {
    private static final String ICONE_APP_PATH = "/br/com/vetus/view/assets/app-icon.png";
    private static Image appIcon;

    public static void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        applyDialogIcon(alert);
        alert.showAndWait();
    }

    public static void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        applyDialogIcon(alert);
        alert.showAndWait();
    }

    public static void showWarning(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        applyDialogIcon(alert);
        alert.showAndWait();
    }

    public static boolean showConfirmation(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        applyDialogIcon(alert);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static void applyDialogIcon(Dialog<?> dialog) {
        if (dialog == null || dialog.getDialogPane() == null) {
            return;
        }

        applyDialogPaneIcon(dialog.getDialogPane());
    }

    private static void applyDialogPaneIcon(DialogPane dialogPane) {
        if (dialogPane.getScene() != null) {
            applyWindowIcon(dialogPane.getScene().getWindow());
        }

        dialogPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                return;
            }

            applyWindowIcon(newScene.getWindow());
            newScene.windowProperty().addListener((windowObs, oldWindow, newWindow) -> applyWindowIcon(newWindow));
        });
    }

    private static void applyWindowIcon(Window window) {
        if (!(window instanceof Stage stage)) {
            return;
        }

        Image icon = getAppIcon();
        if (icon == null) {
            return;
        }

        if (stage.getIcons().isEmpty()) {
            stage.getIcons().add(icon);
        }
    }

    private static Image getAppIcon() {
        if (appIcon == null) {
            var iconUrl = AlertUtil.class.getResource(ICONE_APP_PATH);
            if (iconUrl != null) {
                appIcon = new Image(iconUrl.toExternalForm());
            }
        }
        return appIcon;
    }
}
