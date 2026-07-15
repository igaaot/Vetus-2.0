package br.com.vetus.controller;

import br.com.vetus.model.Familiar;
import br.com.vetus.model.Idoso;
import br.com.vetus.util.FormMaskUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class FamiliarFormController {
    @FXML private Label formTitulo;
    @FXML private Label idosoLabel;
    @FXML private TextField nomeField;
    @FXML private TextField telefoneField;
    @FXML private TextField emailField;
    @FXML private TextField parentescoField;

    private Idoso idosoSelecionado;
    private Familiar familiarEmEdicao;

    @FXML
    public void initialize() {
        FormMaskUtil.applyBrazilPhoneMask(telefoneField);
    }

    public void configurar(Idoso idoso, Familiar familiar) {
        this.idosoSelecionado = idoso;
        this.familiarEmEdicao = familiar;

        idosoLabel.setText(idoso != null ? idoso.getNome() : "Não selecionado");

        if (familiar == null) {
            formTitulo.setText("Cadastrar Familiar");
            return;
        }

        formTitulo.setText("Editar Familiar");
        nomeField.setText(familiar.getNome());
        telefoneField.setText(FormMaskUtil.formatBrazilPhone(familiar.getTelefone()));
        emailField.setText(familiar.getEmail());
        parentescoField.setText(familiar.getParentesco());
    }

    public Familiar criarFamiliarParaPersistencia() {
        Familiar familiar = new Familiar();
        if (familiarEmEdicao != null) {
            familiar.setId(familiarEmEdicao.getId());
        }
        familiar.setNome(nomeField.getText() != null ? nomeField.getText().trim() : null);
        familiar.setTelefone(telefoneField.getText() != null ? telefoneField.getText().trim() : null);
        familiar.setEmail(emailField.getText() != null ? emailField.getText().trim() : null);
        familiar.setParentesco(parentescoField.getText() != null ? parentescoField.getText().trim() : null);
        familiar.setIdoso(idosoSelecionado);
        return familiar;
    }
}
