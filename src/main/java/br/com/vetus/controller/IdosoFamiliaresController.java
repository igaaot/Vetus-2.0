package br.com.vetus.controller;

import br.com.vetus.model.Familiar;
import br.com.vetus.model.Idoso;
import br.com.vetus.util.FormMaskUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.util.List;

public class IdosoFamiliaresController {
    @FXML private Label tituloLabel;
    @FXML private Label resumoLabel;
    @FXML private TableView<Familiar> familiaresTable;
    @FXML private TableColumn<Familiar, String> colNome;
    @FXML private TableColumn<Familiar, String> colParentesco;
    @FXML private TableColumn<Familiar, String> colTelefone;
    @FXML private TableColumn<Familiar, String> colEmail;
    @FXML private VBox vazioContainer;

    @FXML
    public void initialize() {
        colNome.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getNome()));
        colParentesco.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getParentesco()));
        colTelefone.setCellValueFactory(cellData -> new SimpleStringProperty(
                FormMaskUtil.formatBrazilPhone(cellData.getValue().getTelefone())));
        colEmail.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEmail()));
    }

    public void configurar(Idoso idoso, List<Familiar> familiares) {
        tituloLabel.setText("Rede de apoio de " + idoso.getNome());
        resumoLabel.setText(familiares.isEmpty()
                ? "Nenhum familiar cadastrado no momento."
                : familiares.size() + " familiar(es) vinculado(s) a este idoso.");
        familiaresTable.setItems(FXCollections.observableArrayList(familiares));
        familiaresTable.setVisible(!familiares.isEmpty());
        familiaresTable.setManaged(!familiares.isEmpty());
        vazioContainer.setVisible(familiares.isEmpty());
        vazioContainer.setManaged(familiares.isEmpty());
    }
}
