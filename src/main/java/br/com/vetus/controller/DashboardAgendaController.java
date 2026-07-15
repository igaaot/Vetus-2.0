package br.com.vetus.controller;

import br.com.vetus.model.DashboardAgendaItem;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardAgendaController {
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label resumoLabel;
    @FXML private TableView<DashboardAgendaItem> agendaTable;
    @FXML private TableColumn<DashboardAgendaItem, String> colHorario;
    @FXML private TableColumn<DashboardAgendaItem, String> colCategoria;
    @FXML private TableColumn<DashboardAgendaItem, String> colIdoso;
    @FXML private TableColumn<DashboardAgendaItem, String> colDescricao;
    @FXML private TableColumn<DashboardAgendaItem, String> colStatus;

    @FXML
    public void initialize() {
        agendaTable.setPlaceholder(new Label("Nenhum compromisso encontrado para hoje."));
        agendaTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colHorario.setCellValueFactory(cellData -> new SimpleStringProperty(formatarHorario(cellData.getValue().getHorario())));
        colCategoria.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCategoria()));
        colIdoso.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getIdoso()));
        colDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDescricao()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));

        colHorario.setCellFactory(column -> criarCelula(Pos.CENTER));
        colCategoria.setCellFactory(column -> criarCelula(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colStatus.setCellFactory(column -> criarCelula(Pos.CENTER));
    }

    public void configurar(List<DashboardAgendaItem> agenda) {
        resumoLabel.setText(agenda.isEmpty()
                ? "Nenhum item programado para hoje."
                : agenda.size() + " item(ns) programado(s) para hoje.");
        agendaTable.setItems(FXCollections.observableArrayList(agenda));
    }

    private TableCell<DashboardAgendaItem, String> criarCelula(Pos alinhamento) {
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

    private String formatarHorario(LocalTime horario) {
        return horario != null ? HORARIO_FORMATTER.format(horario) : "--:--";
    }
}
