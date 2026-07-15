package br.com.vetus.controller;

import br.com.vetus.model.Idoso;
import br.com.vetus.model.Quarto;
import br.com.vetus.service.QuartoService;
import br.com.vetus.util.FormMaskUtil;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class IdosoFormController {
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label formTitulo;
    @FXML private TextField nomeField;
    @FXML private DatePicker dataNascimentoField;
    @FXML private ComboBox<Integer> anoNascimentoCombo;
    @FXML private TextField cpfField;
    @FXML private ComboBox<Quarto> quartoComboBox;
    @FXML private TextArea observacoesField;

    private final QuartoService quartoService = new QuartoService();
    private Idoso idosoEmEdicao;
    private boolean sincronizandoAnoNascimento;

    @FXML
    public void initialize() {
        FormMaskUtil.applyCpfMask(cpfField);
        configurarCampoDataNascimento();
        quartoComboBox.setItems(FXCollections.observableArrayList(carregarQuartosParaSelecao()));
        quartoComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Quarto item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : formatarQuarto(item));
            }
        });
        quartoComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Quarto item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : formatarQuarto(item));
            }
        });
    }

    public void configurar(Idoso idoso) {
        this.idosoEmEdicao = idoso;
        quartoComboBox.setItems(FXCollections.observableArrayList(carregarQuartosParaSelecao()));

        if (idoso == null) {
            formTitulo.setText("Cadastrar Novo Idoso");
            return;
        }

        formTitulo.setText("Editar Idoso");
        nomeField.setText(idoso.getNome());
        dataNascimentoField.setValue(idoso.getDataNascimento());
        cpfField.setText(FormMaskUtil.formatCpf(idoso.getCpf()));
        observacoesField.setText(idoso.getObservacoesGerais());
        if (idoso.getQuarto() != null) {
            for (Quarto quarto : quartoComboBox.getItems()) {
                if (quarto != null && quarto.getId() != null && quarto.getId().equals(idoso.getQuarto().getId())) {
                    quartoComboBox.setValue(quarto);
                    break;
                }
            }
        }
    }

    public Idoso criarIdosoParaPersistencia() {
        Idoso idoso = new Idoso();
        if (idosoEmEdicao != null) {
            idoso.setId(idosoEmEdicao.getId());
        }
        idoso.setNome(nomeField.getText());
        idoso.setDataNascimento(obterDataNascimentoInformada());
        idoso.setCpf(cpfField.getText());
        idoso.setQuarto(quartoComboBox.getValue());
        idoso.setObservacoesGerais(observacoesField.getText());
        return idoso;
    }

    private void configurarCampoDataNascimento() {
        dataNascimentoField.setEditable(true);
        dataNascimentoField.setPromptText("dd/MM/yyyy");
        dataNascimentoField.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate object) {
                return object != null ? DATA_FORMATTER.format(object) : "";
            }

            @Override
            public LocalDate fromString(String string) {
                if (string == null || string.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(string.trim(), DATA_FORMATTER);
                } catch (DateTimeParseException e) {
                    return dataNascimentoField.getValue();
                }
            }
        });

        List<Integer> anos = IntStream.rangeClosed(Year.now().getValue() - 130, Year.now().getValue())
                .boxed()
                .sorted((a, b) -> Integer.compare(b, a))
                .collect(Collectors.toList());
        anoNascimentoCombo.setItems(FXCollections.observableArrayList(anos));
        anoNascimentoCombo.setPromptText("Ano rapido");
        anoNascimentoCombo.setVisibleRowCount(12);

        dataNascimentoField.valueProperty().addListener((obs, oldValue, newValue) -> sincronizarAnoComData(newValue));
        anoNascimentoCombo.setOnAction(event -> aplicarAnoSelecionado());
    }

    private void sincronizarAnoComData(LocalDate data) {
        if (sincronizandoAnoNascimento) {
            return;
        }
        sincronizandoAnoNascimento = true;
        if (data == null) {
            anoNascimentoCombo.getSelectionModel().clearSelection();
        } else {
            anoNascimentoCombo.setValue(data.getYear());
        }
        sincronizandoAnoNascimento = false;
    }

    private void aplicarAnoSelecionado() {
        if (sincronizandoAnoNascimento) {
            return;
        }
        Integer anoSelecionado = anoNascimentoCombo.getValue();
        if (anoSelecionado == null) {
            return;
        }

        LocalDate dataAtual = dataNascimentoField.getValue();
        LocalDate base = dataAtual != null ? dataAtual : LocalDate.of(anoSelecionado, 1, 1);
        int diaAjustado = Math.min(base.getDayOfMonth(), LocalDate.of(anoSelecionado, base.getMonth(), 1).lengthOfMonth());

        sincronizandoAnoNascimento = true;
        dataNascimentoField.setValue(LocalDate.of(anoSelecionado, base.getMonth(), diaAjustado));
        sincronizandoAnoNascimento = false;
    }

    private LocalDate obterDataNascimentoInformada() {
        String textoDigitado = dataNascimentoField.getEditor() != null
                ? dataNascimentoField.getEditor().getText()
                : null;
        if (textoDigitado == null || textoDigitado.trim().isEmpty()) {
            return dataNascimentoField.getValue();
        }
        try {
            LocalDate data = LocalDate.parse(textoDigitado.trim(), DATA_FORMATTER);
            dataNascimentoField.setValue(data);
            return data;
        } catch (DateTimeParseException e) {
            return dataNascimentoField.getValue();
        }
    }

    private List<Quarto> carregarQuartosParaSelecao() {
        List<Quarto> quartos = new ArrayList<>();
        quartos.add(null);
        quartos.addAll(quartoService.listarAtivos());
        return quartos;
    }
    private String formatarQuarto(Quarto quarto) {
        return quarto == null ? "Sem quarto vinculado" : quarto.toString();
    }
}
