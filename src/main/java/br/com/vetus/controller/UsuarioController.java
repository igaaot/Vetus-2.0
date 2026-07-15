package br.com.vetus.controller;

import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.service.UsuarioService;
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
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.util.List;

public class UsuarioController {
    @FXML private TableView<Usuario> usuariosTable;
    @FXML private TableColumn<Usuario, String> colNome;
    @FXML private TableColumn<Usuario, String> colEmail;
    @FXML private TableColumn<Usuario, String> colPerfil;
    @FXML private TableColumn<Usuario, Boolean> colStatus;
    @FXML private Button btnNovoUsuario;
    @FXML private Button btnEditarUsuario;
    @FXML private Button btnDesativarUsuario;

    private final UsuarioService usuarioService = new UsuarioService();

    @FXML
    public void initialize() {
        usuariosTable.setPlaceholder(new Label("Nenhum usuario cadastrado."));
        usuariosTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPerfil.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarPerfil(cellData.getValue().getPerfil())));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("ativo"));

        colNome.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
        colEmail.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
        colPerfil.setCellFactory(column -> criarCelulaTexto(Pos.CENTER));
        colStatus.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean ativo, boolean empty) {
                super.updateItem(ativo, empty);
                if (empty || ativo == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                setText(ativo ? "Ativo" : "Inativo");
                setAlignment(Pos.CENTER);
                setStyle(ativo
                        ? "-fx-text-fill: #059669; -fx-font-weight: 700;"
                        : "-fx-text-fill: #e11d48; -fx-font-weight: 700;");
            }
        });

        usuariosTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, antigo, atual) -> atualizarBotaoStatus(atual));

        configurarControleAcesso();
        carregarUsuarios();
    }

    private void carregarUsuarios() {
        List<Usuario> usuarios = usuarioService.listarTodos();
        usuariosTable.setItems(FXCollections.observableArrayList(usuarios));
        usuariosTable.refresh();
        atualizarBotaoStatus(usuariosTable.getSelectionModel().getSelectedItem());
    }

    @FXML
    private void handleNovoUsuario() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem cadastrar usuarios.");
            return;
        }

        abrirFormularioUsuario(null);
    }

    @FXML
    private void handleEditarUsuario() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem editar usuarios.");
            return;
        }

        Usuario selecionado = usuariosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um usuario para editar.");
            return;
        }

        abrirFormularioUsuario(selecionado);
    }

    @FXML
    private void handleExcluirUsuario() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem ativar ou desativar usuarios.");
            return;
        }

        Usuario selecionado = usuariosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um usuario para alterar o status.");
            return;
        }

        boolean ativar = !selecionado.isAtivo();
        String acao = ativar ? "ativar" : "desativar";
        String titulo = ativar ? "Confirmar Ativacao" : "Confirmar Desativacao";

        if (!AlertUtil.showConfirmation(titulo,
                "Deseja realmente " + acao + " o usuario " + selecionado.getNome() + "?")) {
            return;
        }

        try {
            boolean usuarioAtivado = usuarioService.alternarStatusUsuario(selecionado.getId());
            carregarUsuarios();
            selecionarUsuarioPorEmail(selecionado.getEmail());
            AlertUtil.showInfo("Sucesso",
                    usuarioAtivado ? "Usuario ativado com sucesso." : "Usuario desativado com sucesso.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            AlertUtil.showError("Erro", "Nao foi possivel alterar o status do usuario: " + e.getMessage());
        }
    }

    private void abrirFormularioUsuario(Usuario usuario) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/usuario-form.fxml"));
            DialogPane dialogPane = loader.load();
            UsuarioFormController formController = loader.getController();

            boolean modoEdicao = usuario != null;
            formController.configurar(usuario);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle(modoEdicao ? "Editar Usuario" : "Novo Usuario");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialog.setResizable(true);

            ButtonType salvarButtonType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
            dialogPane.getButtonTypes().setAll(ButtonType.CANCEL, salvarButtonType);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);
            dialogPane.setPrefWidth(460);

            Button salvarButton = (Button) dialogPane.lookupButton(salvarButtonType);
            salvarButton.addEventFilter(ActionEvent.ACTION, event -> {
                try {
                    Usuario usuarioFormulario = formController.criarUsuarioParaPersistencia();
                    if (modoEdicao) {
                        String novaSenha = formController.deveAlterarSenha()
                                ? formController.getNovaSenhaConfirmada()
                                : null;
                        usuarioService.atualizarUsuario(usuarioFormulario, novaSenha);
                    } else {
                        usuarioFormulario.setSenha(formController.getNovaSenhaConfirmada());
                        usuarioService.cadastrarUsuario(usuarioFormulario);
                    }

                    carregarUsuarios();
                    selecionarUsuarioPorEmail(usuarioFormulario.getEmail());
                    AlertUtil.showInfo("Sucesso",
                            modoEdicao ? "Usuario atualizado com sucesso." : "Usuario cadastrado com sucesso.");
                } catch (IllegalArgumentException e) {
                    AlertUtil.showWarning("Validacao", e.getMessage());
                    event.consume();
                } catch (Exception e) {
                    AlertUtil.showError("Erro", "Nao foi possivel salvar o usuario: " + e.getMessage());
                    event.consume();
                }
            });

            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Nao foi possivel abrir o formulario de usuarios.");
        }
    }

    private void configurarControleAcesso() {
        boolean isAdmin = SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR);
        btnNovoUsuario.setVisible(isAdmin);
        btnNovoUsuario.setManaged(isAdmin);
        btnEditarUsuario.setVisible(isAdmin);
        btnEditarUsuario.setManaged(isAdmin);
        btnDesativarUsuario.setVisible(isAdmin);
        btnDesativarUsuario.setManaged(isAdmin);
        atualizarBotaoStatus(usuariosTable != null ? usuariosTable.getSelectionModel().getSelectedItem() : null);
    }

    private void selecionarUsuarioPorEmail(String email) {
        if (email == null) {
            return;
        }

        for (Usuario usuario : usuariosTable.getItems()) {
            if (email.equalsIgnoreCase(usuario.getEmail())) {
                usuariosTable.getSelectionModel().select(usuario);
                usuariosTable.scrollTo(usuario);
                usuariosTable.refresh();
                atualizarBotaoStatus(usuario);
                break;
            }
        }
    }

    private void atualizarBotaoStatus(Usuario usuario) {
        if (btnDesativarUsuario == null) {
            return;
        }

        if (usuario == null) {
            btnDesativarUsuario.setText("ATIVAR/DESATIVAR");
            return;
        }

        btnDesativarUsuario.setText(usuario.isAtivo() ? "DESATIVAR" : "ATIVAR");
    }

    private TableCell<Usuario, String> criarCelulaTexto(Pos alinhamento) {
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

    private String formatarPerfil(PerfilUsuario perfil) {
        if (perfil == null) {
            return "";
        }

        return switch (perfil) {
            case ADMINISTRADOR -> "Administrador";
            case RECEPCIONISTA -> "Recepcionista";
            case ENFERMEIRO -> "Enfermeiro";
        };
    }
}
