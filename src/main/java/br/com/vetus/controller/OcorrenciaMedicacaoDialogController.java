package br.com.vetus.controller;

import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.StatusMedicamento;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class OcorrenciaMedicacaoDialogController {
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label resumoLabel;
    @FXML private TableView<AdministracaoMedicamento> intercorrenciasTable;
    @FXML private TableColumn<AdministracaoMedicamento, String> colData;
    @FXML private TableColumn<AdministracaoMedicamento, String> colIdoso;
    @FXML private TableColumn<AdministracaoMedicamento, String> colMedicamento;
    @FXML private TableColumn<AdministracaoMedicamento, String> colStatus;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHorario;
    @FXML private Label detalheTituloLabel;
    @FXML private Label detalheStatusLabel;
    @FXML private Label detalheMetaLabel;
    @FXML private TextArea detalheJustificativaArea;

    @FXML
    public void initialize() {
        configurarTabela();
        limparDetalhes();
    }

    public void configurar(List<AdministracaoMedicamento> intercorrencias) {
        List<AdministracaoMedicamento> lista = intercorrencias != null ? intercorrencias : List.of();
        intercorrenciasTable.setItems(FXCollections.observableArrayList(lista));
        intercorrenciasTable.refresh();
        resumoLabel.setText(lista.isEmpty()
                ? "Nenhuma intercorrencia de medicacao encontrada."
                : lista.size() + " intercorrencia(s) com atraso, cancelamento ou justificativa registrada.");

        if (!lista.isEmpty()) {
            intercorrenciasTable.getSelectionModel().selectFirst();
            atualizarDetalhes(lista.get(0));
        } else {
            limparDetalhes();
        }
    }

    private void configurarTabela() {
        intercorrenciasTable.setPlaceholder(new Label("Nenhuma intercorrencia de medicacao encontrada."));
        intercorrenciasTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colData.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarData(cellData.getValue() != null ? cellData.getValue().getData() : null)));
        colIdoso.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeIdoso(cellData.getValue())));
        colMedicamento.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeMedicamento(cellData.getValue())));
        colStatus.setCellValueFactory(cellData ->
                new SimpleStringProperty(traduzirStatus(cellData.getValue())));
        colHorario.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarFaixaHorario(cellData.getValue())));

        colData.setCellFactory(column -> criarCelulaTabela(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelulaTabela(Pos.CENTER_LEFT));
        colMedicamento.setCellFactory(column -> criarCelulaTabela(Pos.CENTER_LEFT));
        colHorario.setCellFactory(column -> criarCelulaTabela(Pos.CENTER));
        colStatus.setCellFactory(column -> new TableCell<>() {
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
                setStyle("-fx-font-weight: 800; -fx-text-fill: " + corStatus(item) + ";");
            }
        });

        intercorrenciasTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, antigo, atual) -> atualizarDetalhes(atual));

        intercorrenciasTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(AdministracaoMedicamento item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                    return;
                }

                String fundo = switch (traduzirStatus(item)) {
                    case "Tomado com atraso" -> "rgba(245, 158, 11, 0.12)";
                    case "Atrasado" -> "rgba(225, 29, 72, 0.12)";
                    case "Cancelado" -> "rgba(124, 58, 237, 0.12)";
                    default -> "transparent";
                };
                setStyle("-fx-background-color: " + fundo + ";");
            }
        });
    }

    private void atualizarDetalhes(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            limparDetalhes();
            return;
        }

        detalheTituloLabel.setText(nomeIdoso(administracao) + " - " + nomeMedicamento(administracao));
        String status = traduzirStatus(administracao);
        detalheStatusLabel.setText(status);
        detalheStatusLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: " + corStatus(status) + ";");
        detalheMetaLabel.setText("Data " + formatarData(administracao.getData())
                + " | Dose prevista " + formatarHorario(administracao.getHorarioPrevisto())
                + " | Real " + formatarHorario(administracao.getHorarioReal())
                + " | Responsavel " + nomeResponsavel(administracao));
        detalheJustificativaArea.setText(justificativa(administracao));
    }

    private void limparDetalhes() {
        detalheTituloLabel.setText("Selecione uma intercorrencia");
        detalheStatusLabel.setText("Status --");
        detalheStatusLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: -fx-secondary;");
        detalheMetaLabel.setText("Ao clicar em uma linha, a justificativa completa aparece aqui.");
        detalheJustificativaArea.clear();
    }

    private String traduzirStatus(AdministracaoMedicamento administracao) {
        if (administracao == null || administracao.getStatus() == null) {
            return "--";
        }

        if (administracao.getStatus() == StatusMedicamento.TOMADO
                && administracao.getMotivoCancelamento() != null
                && !administracao.getMotivoCancelamento().isBlank()) {
            return "Tomado com atraso";
        }

        return switch (administracao.getStatus()) {
            case ATRASADO -> "Atrasado";
            case CANCELADO -> "Cancelado";
            case TOMADO -> "Tomado";
            case RECUSADO -> "Recusado";
            case PENDENTE -> "Pendente";
        };
    }

    private String corStatus(String status) {
        return switch (status) {
            case "Tomado com atraso" -> "#b45309";
            case "Atrasado" -> "#e11d48";
            case "Cancelado" -> "#7c3aed";
            default -> "#1d4ed8";
        };
    }

    private String formatarFaixaHorario(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return "--";
        }
        return formatarHorario(administracao.getHorarioPrevisto()) + " -> " + formatarHorario(administracao.getHorarioReal());
    }

    private String nomeIdoso(AdministracaoMedicamento administracao) {
        Medicamento medicamento = administracao != null ? administracao.getMedicamento() : null;
        return medicamento != null && medicamento.getIdoso() != null
                ? valorOuTraco(medicamento.getIdoso().getNome())
                : "--";
    }

    private String nomeMedicamento(AdministracaoMedicamento administracao) {
        Medicamento medicamento = administracao != null ? administracao.getMedicamento() : null;
        if (medicamento == null) {
            return "--";
        }
        return valorOuTraco(medicamento.getNome()) + " - " + valorOuTraco(medicamento.getDosagem());
    }

    private String nomeResponsavel(AdministracaoMedicamento administracao) {
        return administracao != null && administracao.getResponsavel() != null
                ? valorOuTraco(administracao.getResponsavel().getNome())
                : "--";
    }

    private String justificativa(AdministracaoMedicamento administracao) {
        String justificativa = administracao != null ? administracao.getMotivoCancelamento() : null;
        return justificativa != null && !justificativa.isBlank()
                ? justificativa
                : "Sem justificativa registrada para esta intercorrencia.";
    }

    private String formatarData(LocalDate data) {
        return data != null ? DATA_FORMATTER.format(data) : "--/--/----";
    }

    private String formatarHorario(LocalTime horario) {
        return horario != null ? HORARIO_FORMATTER.format(horario) : "--:--";
    }

    private String valorOuTraco(String valor) {
        return valor != null && !valor.isBlank() ? valor : "--";
    }

    private TableCell<AdministracaoMedicamento, String> criarCelulaTabela(Pos alinhamento) {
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
