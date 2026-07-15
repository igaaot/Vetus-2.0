package br.com.vetus.controller;

import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.service.IdosoService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.FormMaskUtil;
import br.com.vetus.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

import java.time.format.DateTimeFormatter;

public class IdosoDetalhesController {
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label nomeLabel;
    @FXML private Label cpfLabel;
    @FXML private Label nascimentoLabel;
    @FXML private Label quartoLabel;
    @FXML private Label statusQuartoLabel;
    @FXML private TextArea observacoesArea;
    @FXML private Button salvarObservacoesButton;

    private final IdosoService idosoService = new IdosoService();
    private Idoso idosoAtual;

    public void configurar(Idoso idoso) {
        this.idosoAtual = idoso;

        nomeLabel.setText(idoso.getNome());
        String cpfFormatado = FormMaskUtil.formatCpf(idoso.getCpf());
        cpfLabel.setText(cpfFormatado.isBlank() ? "Nao informado" : cpfFormatado);
        nascimentoLabel.setText(idoso.getDataNascimento() != null ? DATA_FORMATTER.format(idoso.getDataNascimento()) : "Nao informado");
        quartoLabel.setText(idoso.getQuarto() != null ? "Quarto " + idoso.getQuarto().getNumero() : "Sem quarto vinculado");
        statusQuartoLabel.setText(idoso.getQuarto() != null ? "Acomodacao ativa" : "Aguardando acomodacao");
        observacoesArea.setText(idoso.getObservacoesGerais() != null && !idoso.getObservacoesGerais().isBlank()
                ? idoso.getObservacoesGerais()
                : "Nenhuma observacao registrada.");

        boolean enfermeiro = SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO);
        observacoesArea.setEditable(enfermeiro);
        salvarObservacoesButton.setVisible(enfermeiro);
        salvarObservacoesButton.setManaged(enfermeiro);
    }

    @FXML
    private void handleSalvarObservacoes() {
        try {
            idosoService.registrarObservacoesGeraisPorEnfermeiro(idosoAtual.getId(), observacoesArea.getText());
            AlertUtil.showInfo("Sucesso", "Observacoes gerais registradas com sucesso.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        }
    }
}
