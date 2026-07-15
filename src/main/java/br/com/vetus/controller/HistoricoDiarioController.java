package br.com.vetus.controller;

import br.com.vetus.model.HistoricoDiarioItem;
import br.com.vetus.service.HistoricoDiarioService;
import br.com.vetus.util.AlertUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class HistoricoDiarioController {
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label resumoLabel;
    @FXML private DatePicker dataFiltro;
    @FXML private TableView<HistoricoDiarioItem> historicoTable;
    @FXML private TableColumn<HistoricoDiarioItem, String> colData;
    @FXML private TableColumn<HistoricoDiarioItem, String> colHorario;
    @FXML private TableColumn<HistoricoDiarioItem, String> colCategoria;
    @FXML private TableColumn<HistoricoDiarioItem, String> colIdoso;
    @FXML private TableColumn<HistoricoDiarioItem, String> colDescricao;
    @FXML private TableColumn<HistoricoDiarioItem, String> colStatus;
    @FXML private TableColumn<HistoricoDiarioItem, String> colResponsavel;

    private final HistoricoDiarioService historicoDiarioService = new HistoricoDiarioService();

    @FXML
    public void initialize() {
        configurarTabela();
        dataFiltro.setValue(LocalDate.now());
        dataFiltro.setOnAction(event -> carregarHistorico());
        carregarHistorico();
    }

    private void configurarTabela() {
        historicoTable.setPlaceholder(new Label("Nenhum registro encontrado para a data selecionada."));
        historicoTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colData.setCellValueFactory(cellData -> new SimpleStringProperty(formatarData(cellData.getValue().getData())));
        colHorario.setCellValueFactory(cellData -> new SimpleStringProperty(formatarHorario(cellData.getValue().getHorario())));
        colCategoria.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCategoria()));
        colIdoso.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getIdoso()));
        colDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDescricao()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
        colResponsavel.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getResponsavel()));

        colData.setCellFactory(column -> criarCelula(Pos.CENTER));
        colHorario.setCellFactory(column -> criarCelula(Pos.CENTER));
        colCategoria.setCellFactory(column -> criarCelula(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colStatus.setCellFactory(column -> criarCelula(Pos.CENTER));
        colResponsavel.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
    }

    @FXML
    private void handleAtualizar() {
        carregarHistorico();
    }

    private void carregarHistorico() {
        try {
            LocalDate data = dataFiltro.getValue() != null ? dataFiltro.getValue() : LocalDate.now();
            List<HistoricoDiarioItem> itens = historicoDiarioService.listarPorData(data);
            historicoTable.setItems(FXCollections.observableArrayList(itens));
            resumoLabel.setText(itens.isEmpty()
                    ? "Nenhum item consolidado em " + formatarData(data) + "."
                    : itens.size() + " item(ns) consolidados em " + formatarData(data) + ".");
            historicoTable.refresh();
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (Exception e) {
            AlertUtil.showError("Erro", "Não foi possível carregar o histórico diário.");
        }
    }

    private String formatarData(LocalDate data) {
        return data != null ? DATA_FORMATTER.format(data) : "--/--/----";
    }

    private String formatarHorario(LocalTime horario) {
        return horario != null ? HORARIO_FORMATTER.format(horario) : "--:--";
    }

    private TableCell<HistoricoDiarioItem, String> criarCelula(Pos alinhamento) {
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
