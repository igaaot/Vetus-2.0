package br.com.vetus.controller;

import br.com.vetus.service.MedicamentoService;
import br.com.vetus.util.AlertUtil;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MedicamentoController {
    private static final Logger logger = LoggerFactory.getLogger(MedicamentoController.class);
    private final MedicamentoService medicamentoService = new MedicamentoService();
    @FXML private TextField nomeField;
    @FXML private TextField dosagemField;
    @FXML private TextField horarioField;
    @FXML private TextArea observacoesField;

    @FXML private void handleSalvar() {
        logger.info("Salvando medicamento...");
        AlertUtil.showInfo("Medicamento", "Medicamento salvo com sucesso.");
    }
}
