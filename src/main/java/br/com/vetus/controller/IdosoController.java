package br.com.vetus.controller;

import br.com.vetus.model.Familiar;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.service.FamiliarService;
import br.com.vetus.service.IdosoService;
import br.com.vetus.util.AlertUtil;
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
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class IdosoController {
    private static final Logger logger = LoggerFactory.getLogger(IdosoController.class);
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TableView<Idoso> idososTable;
    @FXML private TableColumn<Idoso, String> colNome;
    @FXML private TableColumn<Idoso, LocalDate> colDataNascimento;
    @FXML private TableColumn<Idoso, String> colQuarto;
    @FXML private TextField pesquisaField;
    @FXML private Button btnNovoIdoso;
    @FXML private Button btnEditarIdoso;
    @FXML private Button btnExcluirIdoso;

    private final IdosoService idosoService = new IdosoService();
    private final FamiliarService familiarService = new FamiliarService();

    @FXML
    public void initialize() {
        idososTable.setPlaceholder(new Label("Nenhum idoso encontrado."));
        idososTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colDataNascimento.setCellValueFactory(new PropertyValueFactory<>("dataNascimento"));
        colQuarto.setCellValueFactory(cellData -> {
            String numeroQuarto = cellData.getValue().getQuarto() != null
                    ? cellData.getValue().getQuarto().getNumero()
                    : "Sem quarto";
            return new SimpleStringProperty(numeroQuarto);
        });

        colNome.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
        colDataNascimento.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(DATA_FORMATTER.format(item));
                setAlignment(Pos.CENTER);
                setStyle("-fx-text-fill: #1d4ed8; -fx-font-weight: 600;");
            }
        });
        colQuarto.setCellFactory(column -> criarCelulaTexto(Pos.CENTER));

        if (pesquisaField != null) {
            pesquisaField.textProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    carregarIdosos();
                } else {
                    pesquisarIdosos(newVal.trim());
                }
            });
        }

        configurarControleAcesso();
        carregarIdosos();
    }

    private void carregarIdosos() {
        List<Idoso> idosos = idosoService.listarTodos();
        idososTable.setItems(FXCollections.observableArrayList(idosos));
        idososTable.refresh();
    }

    private void pesquisarIdosos(String termo) {
        List<Idoso> resultados = idosoService.pesquisarPorNome(termo);
        idososTable.setItems(FXCollections.observableArrayList(resultados));
        logger.debug("Pesquisa por '{}': {} resultados", termo, resultados.size());
    }

    @FXML
    private void handleNovoIdoso() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas e administradores podem cadastrar idosos.");
            return;
        }

        abrirFormularioIdoso(null);
    }

    @FXML
    private void handleEditarIdoso() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas e administradores podem editar idosos.");
            return;
        }

        Idoso selecionado = idososTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso para editar.");
            return;
        }

        abrirFormularioIdoso(idosoService.buscarPorId(selecionado.getId()));
    }

    @FXML
    private void handleExcluirIdoso() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas e administradores podem excluir idosos.");
            return;
        }

        Idoso selecionado = idososTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso para excluir.");
            return;
        }

        if (AlertUtil.showConfirmation("Confirmar Exclusão", "Deseja realmente excluir o idoso " + selecionado.getNome() + "?")) {
            idosoService.excluirIdoso(selecionado.getId());
            carregarIdosos();
            AlertUtil.showInfo("Sucesso", "Idoso excluido com sucesso.");
            logger.info("Idoso excluido: {}", selecionado.getNome());
        }
    }

    @FXML
    private void handleVerDetalhes() {
        Idoso selecionado = idososTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso para ver detalhes.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/idoso-detalhes.fxml"));
            DialogPane dialogPane = loader.load();
            IdosoDetalhesController controller = loader.getController();
            controller.configurar(idosoService.buscarPorId(selecionado.getId()));

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Detalhes do Idoso");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialogPane.getButtonTypes().setAll(new ButtonType("Fechar", ButtonBar.ButtonData.OK_DONE));
            dialogPane.setPrefWidth(560);
            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Não foi possível abrir os detalhes do idoso.");
        }
    }

    @FXML
    private void handleVerFamiliares() {
        Idoso selecionado = idososTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso para ver seus familiares.");
            return;
        }

        try {
            List<Familiar> familiares = familiarService.listarPorIdoso(selecionado.getId());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/idoso-familiares.fxml"));
            DialogPane dialogPane = loader.load();
            IdosoFamiliaresController controller = loader.getController();
            controller.configurar(idosoService.buscarPorId(selecionado.getId()), familiares);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Familiares do Idoso");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialogPane.getButtonTypes().setAll(new ButtonType("Fechar", ButtonBar.ButtonData.OK_DONE));
            dialogPane.setPrefWidth(720);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);
            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Não foi possível abrir os familiares do idoso.");
        }
    }

    private void abrirFormularioIdoso(Idoso idoso) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/idoso-form.fxml"));
            DialogPane dialogPane = loader.load();
            IdosoFormController formController = loader.getController();
            formController.configurar(idoso);

            boolean modoEdicao = idoso != null;
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle(modoEdicao ? "Editar Idoso" : "Cadastrar Idoso");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialog.setResizable(true);

            ButtonType salvarButtonType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
            dialogPane.getButtonTypes().setAll(ButtonType.CANCEL, salvarButtonType);
            dialogPane.setPrefWidth(560);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);

            Button salvarButton = (Button) dialogPane.lookupButton(salvarButtonType);
            salvarButton.addEventFilter(ActionEvent.ACTION, event -> {
                try {
                    Idoso idosoFormulario = formController.criarIdosoParaPersistencia();
                    if (modoEdicao) {
                        idosoService.atualizarIdoso(idosoFormulario);
                    } else {
                        idosoService.cadastrarIdoso(idosoFormulario);
                    }

                    carregarIdosos();
                    selecionarIdosoPorCpf(idosoFormulario.getCpf());
                    AlertUtil.showInfo("Sucesso",
                            modoEdicao ? "Idoso atualizado com sucesso." : "Idoso cadastrado com sucesso.");
                } catch (IllegalArgumentException e) {
                    AlertUtil.showWarning("Validacao", e.getMessage());
                    event.consume();
                } catch (IllegalStateException e) {
                    AlertUtil.showWarning("Acesso Negado", e.getMessage());
                    event.consume();
                } catch (Exception e) {
                    AlertUtil.showError("Erro", "Não foi possível salvar o idoso: " + e.getMessage());
                    event.consume();
                }
            });

            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Não foi possível abrir o formulário de idosos.");
        }
    }

    private void configurarControleAcesso() {
        boolean podeEditar = SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
        btnNovoIdoso.setVisible(podeEditar);
        btnNovoIdoso.setManaged(podeEditar);
        btnEditarIdoso.setVisible(podeEditar);
        btnEditarIdoso.setManaged(podeEditar);
        btnExcluirIdoso.setVisible(podeEditar);
        btnExcluirIdoso.setManaged(podeEditar);
    }

    private void selecionarIdosoPorCpf(String cpf) {
        if (cpf == null) {
            return;
        }
        String cpfNormalizado = cpf.replaceAll("\\D", "");
        for (Idoso idoso : idososTable.getItems()) {
            String cpfItem = idoso.getCpf() != null ? idoso.getCpf().replaceAll("\\D", "") : "";
            if (cpfNormalizado.equals(cpfItem)) {
                idososTable.getSelectionModel().select(idoso);
                idososTable.scrollTo(idoso);
                idososTable.refresh();
                break;
            }
        }
    }

    private TableCell<Idoso, String> criarCelulaTexto(Pos alinhamento) {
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
