package br.com.vetus.controller;

import br.com.vetus.model.Usuario;
import br.com.vetus.service.UsuarioService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.NavigationUtil;
import br.com.vetus.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginController {
    private static final Logger logger = LoggerFactory.getLogger(LoginController.class);

    @FXML private TextField emailField;
    @FXML private PasswordField senhaField;
    @FXML private Label mensagemErroLabel;
    
    private final UsuarioService usuarioService = new UsuarioService();

    @FXML
    private void handleLogin() {
        String email = emailField.getText();
        String senha = senhaField.getText();
        
        if (email == null || email.trim().isEmpty() || senha == null || senha.trim().isEmpty()) {
            mensagemErroLabel.setText("Por favor, preencha todos os campos.");
            return;
        }
        
        Usuario usuario = usuarioService.autenticar(email.trim(), senha);
        
        if (usuario != null) {
            SessionManager.setUsuarioLogado(usuario);
            NavigationUtil.navigate("dashboard");
            logger.info("Login realizado com sucesso: {}", email);
        } else {
            mensagemErroLabel.setText("E-mail ou senha inv\u00e1lidos.");
            AlertUtil.showError("Erro de Login", "Credenciais inv\u00e1lidas ou usu\u00e1rio inativo.");
            logger.warn("Tentativa de login falhou: {}", email);
        }
    }

    @FXML
    private void handleEsqueciSenha() {
        try {
            String mensagem = usuarioService.solicitarRecuperacaoSenha(emailField.getText());
            mensagemErroLabel.setText(mensagem);
            AlertUtil.showInfo("Recuperação de Senha", mensagem);
        } catch (IllegalArgumentException e) {
            mensagemErroLabel.setText(e.getMessage());
            AlertUtil.showWarning("Recuperação de Senha", e.getMessage());
        }
    }
}
