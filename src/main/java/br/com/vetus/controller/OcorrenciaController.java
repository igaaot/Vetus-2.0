package br.com.vetus.controller;

import br.com.vetus.model.Idoso;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.service.IdosoService;
import br.com.vetus.service.MedicamentoService;
import br.com.vetus.service.OcorrenciaService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class OcorrenciaController {
    private static final Logger logger = LoggerFactory.getLogger(OcorrenciaController.class);
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private ComboBox<Idoso> idosoCombo;
    @FXML private TextArea descricaoField;
    @FXML private Button btnIntercorrenciasMedicacao;
    @FXML private VBox registroOcorrenciaCard;

    @FXML private TableView<Ocorrencia> ocorrenciasTable;
    @FXML private TableColumn<Ocorrencia, String> colData;
    @FXML private TableColumn<Ocorrencia, String> colIdoso;
    @FXML private TableColumn<Ocorrencia, String> colDescricao;
    @FXML private TableColumn<Ocorrencia, String> colResponsavel;

    private final OcorrenciaService ocorrenciaService = new OcorrenciaService();
    private final IdosoService idosoService = new IdosoService();
    private final MedicamentoService medicamentoService = new MedicamentoService();

    @FXML
    public void initialize() {
        configurarTabela();
        carregarIdosos();
        carregarHistorico();
        aplicarControleAcesso();
    }

    private void configurarTabela() {
        ocorrenciasTable.setPlaceholder(new Label("Nenhuma ocorrencia registrada."));
        ocorrenciasTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colData.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarData(cellData.getValue().getData())));
        colIdoso.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeIdoso(cellData.getValue())));
        colDescricao.setCellValueFactory(cellData ->
                new SimpleStringProperty(valorOuTraco(cellData.getValue().getDescricao())));
        colResponsavel.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeResponsavel(cellData.getValue())));

        colData.setCellFactory(column -> criarCelula(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colResponsavel.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
    }

    private void carregarIdosos() {
        List<Idoso> idosos = idosoService.listarTodos();
        idosoCombo.setItems(FXCollections.observableArrayList(idosos));
        if (!idosos.isEmpty() && idosoCombo.getValue() == null) {
            idosoCombo.getSelectionModel().selectFirst();
        }
    }

    private void carregarHistorico() {
        try {
            ocorrenciasTable.setItems(FXCollections.observableArrayList(ocorrenciaService.listarTodas()));
            ocorrenciasTable.refresh();
        } catch (IllegalStateException e) {
            ocorrenciasTable.setItems(FXCollections.observableArrayList());
            logger.warn("Historico de ocorrencias indisponivel para o perfil atual: {}", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao carregar historico de ocorrencias: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel carregar o historico de ocorrencias.");
        }
    }

    @FXML
    private void handleSalvar() {
        try {
            Ocorrencia ocorrencia = new Ocorrencia();
            ocorrencia.setIdoso(idosoCombo.getValue());
            ocorrencia.setDescricao(descricaoField.getText());
            ocorrenciaService.registrarOcorrencia(ocorrencia);
            descricaoField.clear();
            carregarHistorico();
            AlertUtil.showInfo("Sucesso", "Ocorrencia registrada com sucesso.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao registrar ocorrencia: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel registrar a ocorrencia.");
        }
    }

    @FXML
    private void handleAtualizar() {
        carregarHistorico();
    }

    @FXML
    private void handleVerIntercorrenciasMedicacao() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/ocorrencias-medicacao-dialog.fxml"));
            DialogPane dialogPane = loader.load();
            OcorrenciaMedicacaoDialogController controller = loader.getController();
            controller.configurar(medicamentoService.listarIntercorrenciasMedicacao());

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Intercorrencias de Medicacao");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialog.setResizable(true);

            dialogPane.getButtonTypes().setAll(new ButtonType("Fechar", ButtonBar.ButtonData.OK_DONE));
            dialogPane.setPrefWidth(920);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);
            dialog.showAndWait();
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IOException e) {
            logger.error("Erro ao abrir popup de intercorrencias de medicacao: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel abrir as intercorrencias de medicacao.");
        } catch (Exception e) {
            logger.error("Erro ao carregar intercorrencias de medicacao: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel carregar as intercorrencias de medicacao.");
        }
    }

    private void aplicarControleAcesso() {
        boolean podeRegistrar = SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO);
        boolean podeConsultar = SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO, PerfilUsuario.ADMINISTRADOR);
        definirVisibilidade(registroOcorrenciaCard, podeRegistrar);
        idosoCombo.setDisable(!podeRegistrar);
        descricaoField.setDisable(!podeRegistrar);
        if (btnIntercorrenciasMedicacao != null) {
            btnIntercorrenciasMedicacao.setVisible(podeConsultar);
            btnIntercorrenciasMedicacao.setManaged(podeConsultar);
        }
    }

    private void definirVisibilidade(Region node, boolean visivel) {
        if (node == null) {
            return;
        }
        node.setVisible(visivel);
        node.setManaged(visivel);
    }

    private String nomeIdoso(Ocorrencia ocorrencia) {
        return ocorrencia != null && ocorrencia.getIdoso() != null
                ? valorOuTraco(ocorrencia.getIdoso().getNome())
                : "--";
    }

    private String nomeResponsavel(Ocorrencia ocorrencia) {
        return ocorrencia != null && ocorrencia.getResponsavel() != null
                ? valorOuTraco(ocorrencia.getResponsavel().getNome())
                : "--";
    }

    private String formatarData(LocalDateTime data) {
        return data != null ? DATA_FORMATTER.format(data) : "--/--/---- --:--";
    }

    private String valorOuTraco(String valor) {
        return valor != null && !valor.isBlank() ? valor : "--";
    }

    private TableCell<Ocorrencia, String> criarCelula(Pos alinhamento) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(item);
                setAlignment(alinhamento);
                setStyle("-fx-text-fill: #1d4ed8; -fx-font-weight: 600;");
            }
        };
    }
}
