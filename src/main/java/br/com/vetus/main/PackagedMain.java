package br.com.vetus.main;

import java.nio.file.Files;
import java.nio.file.Path;

public final class PackagedMain {
    private PackagedMain() {
    }

    public static void main(String[] args) {
        configurarDiretoriosAplicacao();
        iniciarAplicacao(args);
    }

    private static void configurarDiretoriosAplicacao() {
        Path baseDir = resolverDiretorioBase();
        Path dataDir = baseDir.resolve("data");
        Path logsDir = baseDir.resolve("logs");

        try {
            Files.createDirectories(dataDir);
            Files.createDirectories(logsDir);
        } catch (Exception e) {
            throw new IllegalStateException("Nao foi possivel preparar os diretorios da aplicacao.", e);
        }

        System.setProperty("vetus.appdata.dir", baseDir.toString());
        System.setProperty("vetus.log.dir", logsDir.toString());
    }

    private static Path resolverDiretorioBase() {
        String sistema = System.getProperty("os.name", "").toLowerCase();
        String localAppData = System.getenv("LOCALAPPDATA");
        if (sistema.contains("win") && localAppData != null && !localAppData.isBlank()) {
            return Path.of(localAppData, "Vetus");
        }
        return Path.of(System.getProperty("user.home"), ".vetus");
    }

    private static void iniciarAplicacao(String[] args) {
        try {
            Class<?> mainApp = Class.forName("br.com.vetus.main.MainApp");
            mainApp.getMethod("main", String[].class).invoke(null, (Object) args);
        } catch (Exception e) {
            throw new IllegalStateException("Nao foi possivel iniciar a aplicacao principal.", e);
        }
    }
}
