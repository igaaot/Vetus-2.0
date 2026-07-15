package br.com.vetus.controller;

import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.service.IdosoService;
import br.com.vetus.service.RelatorioService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class RelatorioController {
    private static final Logger logger = LoggerFactory.getLogger(RelatorioController.class);
    private static final DateTimeFormatter ARQUIVO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @FXML private Button exportarRelatorioButton;
    @FXML private Button relatorioGeralButton;
    @FXML private Button relatorioMedicamentosButton;
    @FXML private Button agendaIdosoButton;
    @FXML private ComboBox<Idoso> idosoCombo;
    @FXML private TextArea relatorioArea;

    private final RelatorioService relatorioService = new RelatorioService();
    private final IdosoService idosoService = new IdosoService();
    private String ultimoRelatorio = "";
    private TipoRelatorio ultimoTipo = TipoRelatorio.GERAL;

    @FXML
    public void initialize() {
        configurarAcessoPorPerfil();

        List<Idoso> idosos = idosoService.listarTodos();
        idosoCombo.setItems(FXCollections.observableArrayList(idosos));
        if (!idosos.isEmpty()) {
            idosoCombo.getSelectionModel().selectFirst();
        }
        relatorioArea.setText("Selecione uma opcao para gerar o relatorio.");
    }

    private void configurarAcessoPorPerfil() {
        boolean podeAdministrarRelatorios = SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR);
        boolean podeGerarAgenda = SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR, PerfilUsuario.ENFERMEIRO);

        relatorioGeralButton.setVisible(podeAdministrarRelatorios);
        relatorioGeralButton.setManaged(podeAdministrarRelatorios);
        relatorioMedicamentosButton.setVisible(podeAdministrarRelatorios);
        relatorioMedicamentosButton.setManaged(podeAdministrarRelatorios);
        agendaIdosoButton.setVisible(podeGerarAgenda);
        agendaIdosoButton.setManaged(podeGerarAgenda);
        idosoCombo.setVisible(podeGerarAgenda);
        idosoCombo.setManaged(podeGerarAgenda);
        exportarRelatorioButton.setVisible(podeAdministrarRelatorios || podeGerarAgenda);
        exportarRelatorioButton.setManaged(podeAdministrarRelatorios || podeGerarAgenda);

        if (!podeAdministrarRelatorios && podeGerarAgenda) {
            ultimoTipo = TipoRelatorio.AGENDA;
        }
    }

    @FXML
    private void handleGerarRelatorio() {
        handleRelatorioGeral();
    }

    @FXML
    private void handleRelatorioGeral() {
        try {
            ultimoRelatorio = relatorioService.gerarRelatorioGeralInstituicao();
            ultimoTipo = TipoRelatorio.GERAL;
            relatorioArea.setText(ultimoRelatorio);
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        }
    }

    @FXML
    private void handleRelatorioMedicamentos() {
        try {
            ultimoRelatorio = relatorioService.gerarRelatorioMedicamentos();
            ultimoTipo = TipoRelatorio.MEDICAMENTOS;
            relatorioArea.setText(ultimoRelatorio);
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        }
    }

    @FXML
    private void handleAgendaIdoso() {
        Idoso idoso = idosoCombo.getValue();
        if (idoso == null || idoso.getId() == null) {
            AlertUtil.showWarning("Agenda Diaria", "Selecione um idoso para gerar a agenda.");
            return;
        }

        try {
            ultimoRelatorio = relatorioService.exportarAgendaDiariaIdoso(idoso.getId());
            ultimoTipo = TipoRelatorio.AGENDA;
            relatorioArea.setText(ultimoRelatorio);
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        }
    }

    @FXML
    private void handleExportarRelatorio() {
        if (ultimoRelatorio == null || ultimoRelatorio.isBlank()) {
            AlertUtil.showWarning("Exportacao", "Gere um relatorio antes de exportar.");
            return;
        }

        try {
            Path destino = gerarCaminhoExportacao();
            switch (ultimoTipo) {
                case GERAL -> relatorioService.exportarRelatorioGeralInstituicao(destino);
                case MEDICAMENTOS -> relatorioService.exportarRelatorioMedicamentos(destino);
                case AGENDA -> {
                    Idoso idoso = idosoCombo.getValue();
                    if (idoso == null || idoso.getId() == null) {
                        throw new IllegalArgumentException("Selecione um idoso para exportar a agenda.");
                    }
                    relatorioService.exportarAgendaDiariaIdoso(idoso.getId(), destino);
                }
            }
            AlertUtil.showInfo("Exportacao", "Relatorio em PDF exportado para: " + destino.toAbsolutePath());
            logger.info("Relatorio exportado pela tela: {}", destino.toAbsolutePath());
        } catch (IllegalArgumentException | IllegalStateException e) {
            AlertUtil.showWarning("Exportacao", e.getMessage());
        }
    }

    private Path gerarCaminhoExportacao() {
        String timestamp = LocalDateTime.now().format(ARQUIVO_FORMATTER);
        String nome = switch (ultimoTipo) {
            case GERAL -> "relatorio-geral-";
            case MEDICAMENTOS -> "relatorio-medicamentos-";
            case AGENDA -> "agenda-idoso-";
        };
        return Path.of("relatorios", nome + timestamp + ".pdf");
    }

    private enum TipoRelatorio {
        GERAL,
        MEDICAMENTOS,
        AGENDA
    }
}
