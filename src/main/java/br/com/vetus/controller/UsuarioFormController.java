package br.com.vetus.controller;

import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class UsuarioFormController {
    @FXML private Label formTitulo;
    @FXML private Label senhaHintLabel;
    @FXML private TextField nomeField;
    @FXML private TextField emailField;
    @FXML private ComboBox<PerfilUsuario> perfilComboBox;
    @FXML private CheckBox alterarSenhaCheckBox;
    @FXML private PasswordField senhaField;
    @FXML private PasswordField confirmarSenhaField;

    private Usuario usuarioEmEdicao;
    private boolean modoEdicao;

    @FXML
    public void initialize() {
        perfilComboBox.setItems(FXCollections.observableArrayList(PerfilUsuario.values()));
        perfilComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(PerfilUsuario item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatarPerfil(item));
            }
        });
        perfilComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(PerfilUsuario item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatarPerfil(item));
            }
        });
    }

    public void configurar(Usuario usuario) {
        this.usuarioEmEdicao = usuario;
        this.modoEdicao = usuario != null;

        if (modoEdicao) {
            formTitulo.setText("Editar Usuário");
            nomeField.setText(usuario.getNome());
            emailField.setText(usuario.getEmail());
            perfilComboBox.setValue(usuario.getPerfil());
            alterarSenhaCheckBox.setVisible(true);
            alterarSenhaCheckBox.setManaged(true);
            alterarSenhaCheckBox.setSelected(false);
            senhaHintLabel.setText("Marque a opcao abaixo apenas se quiser alterar a senha.");
        } else {
            formTitulo.setText("Novo Usuário");
            alterarSenhaCheckBox.setVisible(false);
            alterarSenhaCheckBox.setManaged(false);
            senhaHintLabel.setText("Defina a senha inicial do usuário.");
        }

        atualizarEstadoSenha();
    }

    @FXML
    private void handleAlterarSenhaToggle() {
        atualizarEstadoSenha();
    }

    public Usuario criarUsuarioParaPersistencia() {
        Usuario usuario = new Usuario();
        if (modoEdicao && usuarioEmEdicao != null) {
            usuario.setId(usuarioEmEdicao.getId());
            usuario.setAtivo(usuarioEmEdicao.isAtivo());
        } else {
            usuario.setAtivo(true);
        }

        usuario.setNome(nomeField.getText());
        usuario.setEmail(emailField.getText());
        usuario.setPerfil(perfilComboBox.getValue());
        return usuario;
    }

    public boolean deveAlterarSenha() {
        return !modoEdicao || alterarSenhaCheckBox.isSelected();
    }

    public String getNovaSenhaConfirmada() {
        String senha = senhaField.getText();
        String confirmarSenha = confirmarSenhaField.getText();

        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Informe a senha do usuário.");
        }
        if (!senha.equals(confirmarSenha)) {
            throw new IllegalArgumentException("A confirmação da senha não confere.");
        }
        return senha;
    }

    private void atualizarEstadoSenha() {
        boolean habilitarSenha = !modoEdicao || alterarSenhaCheckBox.isSelected();
        senhaField.setDisable(!habilitarSenha);
        confirmarSenhaField.setDisable(!habilitarSenha);

        if (!habilitarSenha) {
            senhaField.clear();
            confirmarSenhaField.clear();
        }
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
