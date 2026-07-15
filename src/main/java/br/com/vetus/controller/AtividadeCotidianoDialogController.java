package br.com.vetus.controller;

import br.com.vetus.model.Idoso;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;

import java.util.List;

public class AtividadeCotidianoDialogController {
    @FXML private Label resumoLabel;
    @FXML private ComboBox<Idoso> idosoComboBox;

    @FXML
    public void initialize() {
        idosoComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Idoso item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : formatarIdoso(item));
            }
        });
        idosoComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Idoso item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : formatarIdoso(item));
            }
        });
    }

    public void configurar(List<Idoso> idosos, Idoso atual) {
        idosoComboBox.setItems(FXCollections.observableArrayList(idosos));
        if (atual != null) {
            for (Idoso idoso : idosoComboBox.getItems()) {
                if (idoso != null && idoso.getId() != null && idoso.getId().equals(atual.getId())) {
                    idosoComboBox.setValue(idoso);
                    break;
                }
            }
        }
        if (idosoComboBox.getValue() == null && !idosoComboBox.getItems().isEmpty()) {
            idosoComboBox.getSelectionModel().selectFirst();
        }
        resumoLabel.setText("Selecione qual idoso tera o cotidiano exibido e ajustado nesta tela.");
    }

    public Idoso getIdosoSelecionado() {
        return idosoComboBox.getValue();
    }

    private String formatarIdoso(Idoso idoso) {
        if (idoso == null) {
            return "Selecione um idoso";
        }
        String quarto = idoso.getQuarto() != null ? idoso.getQuarto().getNumero() : "Sem quarto";
        return idoso.getNome() + " - Quarto " + quarto;
    }
}
