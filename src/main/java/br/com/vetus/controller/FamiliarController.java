package br.com.vetus.controller;

import br.com.vetus.model.Familiar;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.service.FamiliarService;
import br.com.vetus.service.IdosoService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.FormMaskUtil;
import br.com.vetus.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.Region;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class FamiliarController {
    private static final Logger logger = LoggerFactory.getLogger(FamiliarController.class);

    @FXML private ComboBox<Idoso> idosoComboBox;
    @FXML private TableView<Familiar> familiaresTable;
    @FXML private TableColumn<Familiar, String> colNome;
    @FXML private TableColumn<Familiar, String> colTelefone;
    @FXML private TableColumn<Familiar, String> colEmail;
    @FXML private TableColumn<Familiar, String> colParentesco;
    @FXML private TableColumn<Familiar, String> colIdoso;
    @FXML private Button btnNovo;
    @FXML private Button btnEditar;
    @FXML private Button btnExcluir;

    private final FamiliarService familiarService = new FamiliarService();
    private final IdosoService idosoService = new IdosoService();

    @FXML
    public void initialize() {
        familiaresTable.setPlaceholder(new Label("Selecione um idoso para visualizar os familiares."));
        familiaresTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colNome.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getNome()));
        colTelefone.setCellValueFactory(cellData -> new SimpleStringProperty(
                FormMaskUtil.formatBrazilPhone(cellData.getValue().getTelefone())));
        colEmail.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEmail()));
        colParentesco.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getParentesco()));
        colIdoso.setCellValueFactory(cellData -> {
            Idoso idoso = cellData.getValue().getIdoso();
            return new SimpleStringProperty(idoso != null ? idoso.getNome() : "N/A");
        });

        colNome.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
        colTelefone.setCellFactory(column -> criarCelulaTexto(Pos.CENTER));
        colEmail.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
        colParentesco.setCellFactory(column -> criarCelulaTexto(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));

        carregarIdosos();
        configurarControleAcesso();
        idosoComboBox.setOnAction(e -> carregarFamiliares());
    }

    private void carregarIdosos() {
        List<Idoso> idosos = idosoService.listarTodos();
        idosoComboBox.setItems(FXCollections.observableArrayList(idosos));
        idosoComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Idoso idoso) {
                return idoso != null ? idoso.getNome() : "";
            }

            @Override
            public Idoso fromString(String string) {
                return null;
            }
        });
        idosoComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Idoso item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getNome());
            }
        });
        idosoComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Idoso item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getNome());
            }
        });
    }

    private void carregarFamiliares() {
        Idoso idosoSelecionado = idosoComboBox.getValue();
        if (idosoSelecionado == null) {
            familiaresTable.getItems().clear();
            familiaresTable.setPlaceholder(new Label("Selecione um idoso para visualizar os familiares."));
            return;
        }

        List<Familiar> familiares = familiarService.listarPorIdoso(idosoSelecionado.getId());
        familiaresTable.setItems(FXCollections.observableArrayList(familiares));
        familiaresTable.setPlaceholder(new Label("Nenhum familiar cadastrado para este idoso."));
        logger.debug("Carregados {} familiares do idoso {}", familiares.size(), idosoSelecionado.getNome());
    }

    private void configurarControleAcesso() {
        boolean podeEditar = SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA);
        btnNovo.setVisible(podeEditar);
        btnNovo.setManaged(podeEditar);
        btnEditar.setVisible(podeEditar);
        btnEditar.setManaged(podeEditar);
        btnExcluir.setVisible(podeEditar);
        btnExcluir.setManaged(podeEditar);
    }

    @FXML
    private void handleNovoFamiliar() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas podem cadastrar familiares.");
            return;
        }

        Idoso idosoSelecionado = idosoComboBox.getValue();
        if (idosoSelecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso antes de cadastrar um familiar.");
            return;
        }

        abrirFormularioFamiliar(idosoSelecionado, null);
    }

    @FXML
    private void handleEditarFamiliar() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas podem editar familiares.");
            return;
        }

        Idoso idosoSelecionado = idosoComboBox.getValue();
        Familiar selecionado = familiaresTable.getSelectionModel().getSelectedItem();
        if (idosoSelecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso antes de editar um familiar.");
            return;
        }
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um familiar para editar.");
            return;
        }

        abrirFormularioFamiliar(idosoSelecionado, familiarService.buscarPorId(selecionado.getId()));
    }

    @FXML
    private void handleExcluirFamiliar() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas podem excluir familiares.");
            return;
        }

        Familiar selecionado = familiaresTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um familiar para excluir.");
            return;
        }

        if (AlertUtil.showConfirmation("Confirmar Exclusão",
                "Deseja realmente excluir o familiar " + selecionado.getNome() + "?")) {
            try {
                familiarService.excluirFamiliar(selecionado.getId());
                carregarFamiliares();
                AlertUtil.showInfo("Sucesso", "Familiar excluido com sucesso.");
                logger.info("Familiar excluido: {}", selecionado.getNome());
            } catch (IllegalStateException e) {
                AlertUtil.showWarning("Acesso Negado", e.getMessage());
            } catch (Exception e) {
                logger.error("Erro ao excluir familiar: {}", e.getMessage());
                AlertUtil.showError("Erro", "Erro ao excluir familiar: " + e.getMessage());
            }
        }
    }

    private void abrirFormularioFamiliar(Idoso idosoSelecionado, Familiar familiar) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/familiar-form.fxml"));
            DialogPane dialogPane = loader.load();
            FamiliarFormController formController = loader.getController();
            boolean modoEdicao = familiar != null;
            formController.configurar(idosoSelecionado, familiar);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle(modoEdicao ? "Editar Familiar" : "Novo Familiar");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialog.setResizable(true);

            ButtonType salvarButtonType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
            dialogPane.getButtonTypes().setAll(ButtonType.CANCEL, salvarButtonType);
            dialogPane.setPrefWidth(540);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);

            Button salvarButton = (Button) dialogPane.lookupButton(salvarButtonType);
            salvarButton.addEventFilter(ActionEvent.ACTION, event -> {
                try {
                    Familiar familiarFormulario = formController.criarFamiliarParaPersistencia();
                    if (modoEdicao) {
                        familiarService.atualizarFamiliar(familiarFormulario);
                    } else {
                        familiarService.cadastrarFamiliar(familiarFormulario);
                    }

                    carregarFamiliares();
                    selecionarFamiliarPorEmail(familiarFormulario.getEmail());
                    AlertUtil.showInfo("Sucesso",
                            modoEdicao ? "Familiar atualizado com sucesso." : "Familiar cadastrado com sucesso.");
                } catch (IllegalArgumentException e) {
                    AlertUtil.showWarning("Validacao", e.getMessage());
                    event.consume();
                } catch (IllegalStateException e) {
                    AlertUtil.showWarning("Acesso Negado", e.getMessage());
                    event.consume();
                } catch (Exception e) {
                    AlertUtil.showError("Erro", "Não foi possível salvar o familiar: " + e.getMessage());
                    event.consume();
                }
            });

            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Não foi possível abrir o formulário de familiares.");
        }
    }

    private void selecionarFamiliarPorEmail(String email) {
        if (email == null) {
            return;
        }
        for (Familiar familiar : familiaresTable.getItems()) {
            if (email.equalsIgnoreCase(familiar.getEmail())) {
                familiaresTable.getSelectionModel().select(familiar);
                familiaresTable.scrollTo(familiar);
                familiaresTable.refresh();
                break;
            }
        }
    }

    private TableCell<Familiar, String> criarCelulaTexto(Pos alinhamento) {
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
