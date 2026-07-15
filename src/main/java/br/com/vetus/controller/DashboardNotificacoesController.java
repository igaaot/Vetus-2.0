package br.com.vetus.controller;

import br.com.vetus.model.DashboardNotificacao;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;

import java.util.List;

public class DashboardNotificacoesController {
    @FXML private Label resumoLabel;
    @FXML private TableView<DashboardNotificacao> notificacoesTable;
    @FXML private TableColumn<DashboardNotificacao, String> colPrioridade;
    @FXML private TableColumn<DashboardNotificacao, String> colTitulo;
    @FXML private TableColumn<DashboardNotificacao, String> colDescricao;
    @FXML private Label detalheTituloLabel;
    @FXML private Label detalhePrioridadeLabel;
    @FXML private Label detalheResumoLabel;
    @FXML private TextArea detalheDescricaoArea;

    @FXML
    public void initialize() {
        notificacoesTable.setPlaceholder(new Label("Nenhuma notificacao encontrada."));
        notificacoesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colPrioridade.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getPrioridade()));
        colTitulo.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTitulo()));
        colDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDescricao()));

        colPrioridade.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(item);
                setAlignment(Pos.CENTER);
                setStyle("-fx-text-fill: " + corPrioridade(item) + "; -fx-font-weight: 800;");
            }
        });
        colTitulo.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));

        notificacoesTable.getSelectionModel().selectedItemProperty().addListener((obs, antigo, atual) ->
                atualizarDetalhes(atual));
        notificacoesTable.setRowFactory(table -> {
            TableRow<DashboardNotificacao> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty()) {
                    notificacoesTable.getSelectionModel().select(row.getItem());
                    atualizarDetalhes(row.getItem());
                }
            });
            return row;
        });

        limparDetalhes();
    }

    public void configurar(List<DashboardNotificacao> notificacoes) {
        resumoLabel.setText(notificacoes.isEmpty()
                ? "Nenhum alerta encontrado."
                : "Clique em uma notificacao para ver o conteudo completo. "
                + notificacoes.size() + " notificacao(oes) disponivel(is).");
        notificacoesTable.setItems(FXCollections.observableArrayList(notificacoes));
        if (!notificacoes.isEmpty()) {
            notificacoesTable.getSelectionModel().selectFirst();
            atualizarDetalhes(notificacoes.get(0));
        } else {
            limparDetalhes();
        }
    }

    private TableCell<DashboardNotificacao, String> criarCelula(Pos alinhamento) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    setTooltip(null);
                    return;
                }
                setText(item);
                setAlignment(alinhamento);
                setStyle("-fx-text-fill: #1d4ed8; -fx-font-weight: 600;");
                setTooltip(new Tooltip(item));
            }
        };
    }

    private void atualizarDetalhes(DashboardNotificacao notificacao) {
        if (notificacao == null) {
            limparDetalhes();
            return;
        }

        detalheTituloLabel.setText(notificacao.getTitulo());
        detalhePrioridadeLabel.setText("Prioridade " + notificacao.getPrioridade());
        detalhePrioridadeLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: "
                + corPrioridade(notificacao.getPrioridade()) + ";");
        detalheResumoLabel.setText("Leitura completa da notificacao selecionada.");
        detalheDescricaoArea.setText(notificacao.getDescricao());
    }

    private void limparDetalhes() {
        detalheTituloLabel.setText("Selecione uma notificacao");
        detalhePrioridadeLabel.setText("Prioridade --");
        detalhePrioridadeLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: #64748b;");
        detalheResumoLabel.setText("Ao clicar em uma linha, o texto completo aparece aqui sem corte.");
        detalheDescricaoArea.setText("");
    }

    private String corPrioridade(String prioridade) {
        return switch (prioridade) {
            case "Alta" -> "#e11d48";
            case "Media" -> "#d97706";
            default -> "#0f766e";
        };
    }
}
