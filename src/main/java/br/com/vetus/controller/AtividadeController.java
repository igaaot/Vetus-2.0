package br.com.vetus.controller;

import br.com.vetus.model.Atividade;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.service.AtividadeService;
import br.com.vetus.service.IdosoService;
import br.com.vetus.service.RelatorioService;
import br.com.vetus.util.AtividadeNavegacaoContext;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

public class AtividadeController {
    private static final Logger logger = LoggerFactory.getLogger(AtividadeController.class);
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter ARQUIVO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @FXML private Label idosoSelecionadoLabel;
    @FXML private Label contextoCotidianoLabel;
    @FXML private Label faixaHorarioLabel;
    @FXML private Label permissaoCotidianoLabel;
    @FXML private ComboBox<Atividade> cotidianoPadraoCombo;
    @FXML private CheckBox aplicarTodosCheck;
    @FXML private TextField descricaoPadraoField;
    @FXML private TextField horarioPadraoField;
    @FXML private Button atualizarPadraoButton;
    @FXML private Button gerarHojeButton;
    @FXML private Button exportarAgendaButton;
    @FXML private Button marcarRealizadaButton;
    @FXML private Button marcarPendenteButton;
    @FXML private Button ajustarDiaAtualButton;
    @FXML private VBox padraoEditorSection;
    @FXML private VBox padroesTableSection;
    @FXML private VBox historicoSection;

    @FXML private TableView<Atividade> padroesTable;
    @FXML private TableColumn<Atividade, String> colPadraoIdoso;
    @FXML private TableColumn<Atividade, String> colPadraoHorario;
    @FXML private TableColumn<Atividade, String> colPadraoDescricao;

    @FXML private TableView<Atividade> atividadesHojeTable;
    @FXML private TableColumn<Atividade, String> colHojeHorario;
    @FXML private TableColumn<Atividade, String> colHojeIdoso;
    @FXML private TableColumn<Atividade, String> colHojeDescricao;
    @FXML private TableColumn<Atividade, String> colHojeStatus;
    @FXML private TableColumn<Atividade, String> colHojeResponsavel;

    @FXML private TextField ajusteDescricaoField;
    @FXML private TextField ajusteHorarioField;

    @FXML private TableView<Atividade> historicoTable;
    @FXML private TableColumn<Atividade, String> colHistoricoData;
    @FXML private TableColumn<Atividade, String> colHistoricoIdoso;
    @FXML private TableColumn<Atividade, String> colHistoricoHorario;
    @FXML private TableColumn<Atividade, String> colHistoricoDescricao;
    @FXML private TableColumn<Atividade, String> colHistoricoStatus;
    @FXML private TableColumn<Atividade, String> colHistoricoResponsavel;

    private final AtividadeService atividadeService = new AtividadeService();
    private final IdosoService idosoService = new IdosoService();
    private final RelatorioService relatorioService = new RelatorioService();
    private Idoso idosoSelecionado;
    private List<Idoso> idososDisponiveis = List.of();

    @FXML
    public void initialize() {
        configurarComboCotidiano();
        configurarTabelaPadroes();
        configurarTabelaHoje();
        configurarTabelaHistorico();
        configurarControleAcesso();
        carregarDados();
    }

    private void configurarControleAcesso() {
        boolean podeEditarPadrao = SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
        boolean perfilEnfermeiro = SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO);

        cotidianoPadraoCombo.setDisable(!podeEditarPadrao);
        horarioPadraoField.setDisable(!podeEditarPadrao);
        descricaoPadraoField.setDisable(!podeEditarPadrao);
        aplicarTodosCheck.setDisable(!podeEditarPadrao);
        atualizarPadraoButton.setDisable(!podeEditarPadrao);

        setSectionVisible(padraoEditorSection, !perfilEnfermeiro);
        setSectionVisible(padroesTableSection, !perfilEnfermeiro);
        setSectionVisible(historicoSection, !perfilEnfermeiro);

        setControlVisible(gerarHojeButton, perfilEnfermeiro);
        setControlVisible(exportarAgendaButton, perfilEnfermeiro);
        setControlVisible(marcarRealizadaButton, perfilEnfermeiro);
        setControlVisible(marcarPendenteButton, perfilEnfermeiro);
        setControlVisible(ajustarDiaAtualButton, perfilEnfermeiro);

        if (podeEditarPadrao) {
            permissaoCotidianoLabel.setText("Edite um slot ja existente e escolha se a mudanca vale para todos ou so para o idoso atual.");
        } else {
            permissaoCotidianoLabel.setText("Edicao do cotidiano padrao disponivel apenas para recepcionista ou administrador.");
        }
    }

    private void configurarComboCotidiano() {
        cotidianoPadraoCombo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Atividade item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : formatarNomeCotidiano(item));
            }
        });
        cotidianoPadraoCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Atividade item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : formatarNomeCotidiano(item));
            }
        });
        cotidianoPadraoCombo.valueProperty().addListener((obs, antigo, atual) -> preencherFormularioPadrao(atual));
    }

    private void configurarTabelaPadroes() {
        padroesTable.setPlaceholder(new Label("Nenhum cotidiano padrao cadastrado para este idoso."));
        padroesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colPadraoIdoso.setCellValueFactory(cellData -> new SimpleStringProperty(abrangenciaPadrao(cellData.getValue())));
        colPadraoHorario.setCellValueFactory(cellData -> new SimpleStringProperty(formatarHorario(cellData.getValue().getHorario())));
        colPadraoDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(valorOuTraco(cellData.getValue().getDescricao())));

        colPadraoIdoso.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colPadraoHorario.setCellFactory(column -> criarCelula(Pos.CENTER));
        colPadraoDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));

        padroesTable.setRowFactory(table -> {
            TableRow<Atividade> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (row.getItem() != null) {
                    selecionarCotidianoNoCombo(row.getItem());
                }
            });
            return row;
        });
    }

    private void configurarTabelaHoje() {
        atividadesHojeTable.setPlaceholder(new Label("Nenhuma atividade gerada para hoje."));
        atividadesHojeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colHojeHorario.setCellValueFactory(cellData -> new SimpleStringProperty(formatarHorario(cellData.getValue().getHorario())));
        colHojeIdoso.setCellValueFactory(cellData -> new SimpleStringProperty(nomeIdoso(cellData.getValue())));
        colHojeDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(valorOuTraco(cellData.getValue().getDescricao())));
        colHojeStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().isRealizada() ? "Realizada" : "Pendente"));
        colHojeResponsavel.setCellValueFactory(cellData -> new SimpleStringProperty(nomeResponsavel(cellData.getValue())));

        colHojeHorario.setCellFactory(column -> criarCelula(Pos.CENTER));
        colHojeIdoso.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colHojeDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colHojeStatus.setCellFactory(column -> criarCelulaStatus());
        colHojeResponsavel.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));

        atividadesHojeTable.setRowFactory(table -> {
            TableRow<Atividade> row = new TableRow<>();
            row.setOnMouseClicked(event -> preencherAjuste(row.getItem()));
            return row;
        });
    }

    private void configurarTabelaHistorico() {
        historicoTable.setPlaceholder(new Label("Nenhum historico de atividades encontrado para este idoso."));
        historicoTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colHistoricoData.setCellValueFactory(cellData -> new SimpleStringProperty(formatarData(cellData.getValue().getDataReferencia())));
        colHistoricoIdoso.setCellValueFactory(cellData -> new SimpleStringProperty(nomeIdoso(cellData.getValue())));
        colHistoricoHorario.setCellValueFactory(cellData -> new SimpleStringProperty(formatarHorario(cellData.getValue().getHorario())));
        colHistoricoDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(valorOuTraco(cellData.getValue().getDescricao())));
        colHistoricoStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().isRealizada() ? "Realizada" : "Pendente"));
        colHistoricoResponsavel.setCellValueFactory(cellData -> new SimpleStringProperty(nomeResponsavel(cellData.getValue())));

        colHistoricoData.setCellFactory(column -> criarCelula(Pos.CENTER));
        colHistoricoIdoso.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colHistoricoHorario.setCellFactory(column -> criarCelula(Pos.CENTER));
        colHistoricoDescricao.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
        colHistoricoStatus.setCellFactory(column -> criarCelulaStatus());
        colHistoricoResponsavel.setCellFactory(column -> criarCelula(Pos.CENTER_LEFT));
    }

    private void carregarDados() {
        carregarIdosos();
        recarregarContextoAtual();
    }

    private void carregarIdosos() {
        idososDisponiveis = idosoService.listarTodos();
        if (idososDisponiveis.isEmpty()) {
            definirIdosoSelecionado(null);
            return;
        }

        Long idSolicitado = AtividadeNavegacaoContext.consumirIdosoSelecionadoId();
        Long idAtual = idSolicitado != null ? idSolicitado : (idosoSelecionado != null ? idosoSelecionado.getId() : null);
        Idoso encontrado = idososDisponiveis.stream()
                .filter(idoso -> idoso != null && idoso.getId() != null && idoso.getId().equals(idAtual))
                .findFirst()
                .orElse(idososDisponiveis.get(0));
        definirIdosoSelecionado(encontrado);
    }

    private void recarregarContextoAtual() {
        atualizarCabecalhoContexto();
        carregarPadroes();
        carregarAtividadesHoje();
        carregarHistorico();
        limparAjuste();
    }

    private void definirIdosoSelecionado(Idoso idoso) {
        this.idosoSelecionado = idoso;
        atualizarCabecalhoContexto();
    }

    private void atualizarCabecalhoContexto() {
        if (idosoSelecionado == null) {
            idosoSelecionadoLabel.setText("Nenhum idoso selecionado");
            contextoCotidianoLabel.setText("Cadastre um idoso para visualizar e ajustar o cotidiano diario individual.");
            return;
        }

        String quarto = idosoSelecionado.getQuarto() != null ? idosoSelecionado.getQuarto().getNumero() : "Sem quarto";
        idosoSelecionadoLabel.setText(idosoSelecionado.getNome());
        if (SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO)) {
            contextoCotidianoLabel.setText("Quarto " + quarto + " - marque, ajuste o dia atual e exporte a agenda somente deste idoso.");
        } else {
            contextoCotidianoLabel.setText("Quarto " + quarto + " - atividades e historico exibidos somente deste idoso.");
        }
    }

    private void carregarPadroes() {
        List<Atividade> padroes = atividadeService.listarPadroesPorIdoso(idosoSelecionado != null ? idosoSelecionado.getId() : null);
        padroesTable.setItems(FXCollections.observableArrayList(padroes));
        padroesTable.refresh();

        cotidianoPadraoCombo.setItems(FXCollections.observableArrayList(padroes));
        if (!padroes.isEmpty()) {
            Atividade atual = cotidianoPadraoCombo.getValue();
            Atividade selecionado = padroes.stream()
                    .filter(item -> atual != null
                            && Objects.equals(item.getCodigoPadrao(), atual.getCodigoPadrao())
                            && Objects.equals(idosoId(item), idosoId(atual)))
                    .findFirst()
                    .orElse(padroes.get(0));
            cotidianoPadraoCombo.setValue(selecionado);
        } else {
            cotidianoPadraoCombo.setValue(null);
            limparFormularioPadrao();
        }
    }

    private void carregarAtividadesHoje() {
        atividadesHojeTable.setItems(FXCollections.observableArrayList(
                atividadeService.listarPorDataEIdoso(LocalDate.now(), idosoSelecionado != null ? idosoSelecionado.getId() : null)));
        atividadesHojeTable.refresh();
    }

    private void carregarHistorico() {
        historicoTable.setItems(FXCollections.observableArrayList(
                atividadeService.listarHistoricoPorIdoso(idosoSelecionado != null ? idosoSelecionado.getId() : null)));
        historicoTable.refresh();
    }

    @FXML
    private void handleSalvar() {
        try {
            Atividade selecionado = cotidianoSelecionadoObrigatorio();
            atividadeService.atualizarCotidianoPadrao(
                    selecionado.getId(),
                    idosoSelecionado != null ? idosoSelecionado.getId() : null,
                    aplicarTodosCheck.isSelected(),
                    descricaoPadraoField.getText(),
                    parseHorario(horarioPadraoField.getText()));

            recarregarContextoAtual();
            AlertUtil.showInfo("Sucesso", "Cotidiano padrao atualizado com sucesso.");
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao atualizar atividade padrao: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel atualizar o cotidiano.");
        }
    }

    @FXML
    private void handleGerarHoje() {
        try {
            Idoso idoso = idosoSelecionadoObrigatorio();
            atividadeService.gerarCotidianoDiario(idoso.getId(), null);
            recarregarContextoAtual();
            AlertUtil.showInfo("Sucesso", "Cotidiano diario garantido para " + idoso.getNome() + ".");
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao gerar cotidiano diario: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel gerar o cotidiano diario.");
        }
    }

    @FXML
    private void handleExportarAgenda() {
        try {
            Idoso idoso = idosoSelecionadoObrigatorio();
            String timestamp = LocalDateTime.now().format(ARQUIVO_FORMATTER);
            Path destino = Path.of("relatorios", "agenda-idoso-" + timestamp + ".pdf");
            relatorioService.exportarAgendaDiariaIdoso(idoso.getId(), destino);
            AlertUtil.showInfo("Exportacao", "Agenda em PDF exportada para: " + destino.toAbsolutePath());
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        }
    }

    @FXML
    private void handleTrocarCotidiano() {
        if (idososDisponiveis.isEmpty()) {
            AlertUtil.showWarning("Aviso", "Nao ha idosos cadastrados para trocar o cotidiano.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/atividade-cotidiano-dialog.fxml"));
            DialogPane dialogPane = loader.load();
            AtividadeCotidianoDialogController controller = loader.getController();
            controller.configurar(idososDisponiveis, idosoSelecionado);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Trocar Cotidiano");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);

            ButtonType confirmarButtonType = new ButtonType("Aplicar", ButtonBar.ButtonData.OK_DONE);
            dialogPane.getButtonTypes().setAll(ButtonType.CANCEL, confirmarButtonType);
            dialogPane.setPrefWidth(520);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);

            dialog.showAndWait().ifPresent(buttonType -> {
                if (buttonType == confirmarButtonType) {
                    Idoso novoSelecionado = controller.getIdosoSelecionado();
                    if (novoSelecionado != null) {
                        definirIdosoSelecionado(novoSelecionado);
                        recarregarContextoAtual();
                    }
                }
            });
        } catch (IOException e) {
            logger.error("Erro ao abrir popup de troca de cotidiano: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel abrir a troca de cotidiano.");
        }
    }

    @FXML
    private void handleMarcarRealizada() {
        try {
            Atividade atividade = atividadeSelecionada();
            atividadeService.marcarAtividadeRealizada(atividade.getId());
            recarregarContextoAtual();
            AlertUtil.showInfo("Sucesso", "Atividade marcada como realizada.");
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        }
    }

    @FXML
    private void handleMarcarPendente() {
        try {
            Atividade atividade = atividadeSelecionada();
            atividadeService.marcarAtividadePendente(atividade.getId());
            recarregarContextoAtual();
            AlertUtil.showInfo("Sucesso", "Atividade marcada como pendente.");
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        }
    }

    @FXML
    private void handleAjustarDiaAtual() {
        try {
            Atividade selecionada = atividadeSelecionada();
            Atividade ajuste = new Atividade();
            ajuste.setId(selecionada.getId());
            ajuste.setDescricao(ajusteDescricaoField.getText());
            ajuste.setHorario(parseHorario(ajusteHorarioField.getText()));
            atividadeService.ajustarAtividadeSomenteNoDiaAtual(ajuste);
            recarregarContextoAtual();
            AlertUtil.showInfo("Sucesso", "Atividade do dia atual ajustada sem alterar o padrao.");
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao ajustar atividade do dia: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel ajustar a atividade.");
        }
    }

    @FXML
    private void handleAtualizarListas() {
        carregarDados();
    }

    private void preencherFormularioPadrao(Atividade atividade) {
        if (atividade == null) {
            limparFormularioPadrao();
            return;
        }

        descricaoPadraoField.setText(atividade.getDescricao());
        horarioPadraoField.setText(formatarHorario(atividade.getHorario()));
        aplicarTodosCheck.setSelected(atividade.getIdoso() == null);
        faixaHorarioLabel.setText("Faixa permitida: " + formatarHorario(atividade.getHorarioMinimo())
                + " ate " + formatarHorario(atividade.getHorarioMaximo()));
    }

    private void limparFormularioPadrao() {
        descricaoPadraoField.clear();
        horarioPadraoField.clear();
        faixaHorarioLabel.setText("Selecione um cotidiano para editar.");
        aplicarTodosCheck.setSelected(false);
    }

    private void selecionarCotidianoNoCombo(Atividade atividade) {
        if (atividade == null) {
            return;
        }
        for (Atividade item : cotidianoPadraoCombo.getItems()) {
            boolean mesmoCodigo = Objects.equals(item.getCodigoPadrao(), atividade.getCodigoPadrao());
            boolean mesmoEscopo = Objects.equals(idosoId(item), idosoId(atividade));
            if (mesmoCodigo && mesmoEscopo) {
                cotidianoPadraoCombo.setValue(item);
                break;
            }
        }
    }

    private Atividade atividadeSelecionada() {
        Atividade atividade = atividadesHojeTable.getSelectionModel().getSelectedItem();
        if (atividade == null) {
            throw new IllegalArgumentException("Selecione uma atividade do dia.");
        }
        return atividade;
    }

    private Atividade cotidianoSelecionadoObrigatorio() {
        Atividade atividade = cotidianoPadraoCombo.getValue();
        if (atividade == null || atividade.getId() == null) {
            throw new IllegalArgumentException("Selecione um cotidiano ja cadastrado.");
        }
        return atividade;
    }

    private Idoso idosoSelecionadoObrigatorio() {
        if (idosoSelecionado == null || idosoSelecionado.getId() == null) {
            throw new IllegalArgumentException("Selecione um idoso para continuar.");
        }
        return idosoSelecionado;
    }

    private void preencherAjuste(Atividade atividade) {
        if (atividade == null) {
            return;
        }
        ajusteDescricaoField.setText(atividade.getDescricao());
        ajusteHorarioField.setText(formatarHorario(atividade.getHorario()));
    }

    private LocalTime parseHorario(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Informe o horario da atividade no formato HH:mm.");
        }
        try {
            return LocalTime.parse(texto.trim(), HORARIO_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Horario invalido. Use o formato HH:mm.");
        }
    }

    private void limparAjuste() {
        ajusteDescricaoField.clear();
        ajusteHorarioField.clear();
    }

    private String formatarNomeCotidiano(Atividade atividade) {
        if (atividade == null) {
            return "Selecione um cotidiano";
        }
        return formatarHorario(atividade.getHorario()) + " - " + valorOuTraco(atividade.getDescricao());
    }

    private String abrangenciaPadrao(Atividade atividade) {
        if (atividade == null) {
            return "--";
        }
        return atividade.getIdoso() != null ? valorOuTraco(atividade.getIdoso().getNome()) : "Todos os idosos";
    }

    private String nomeIdoso(Atividade atividade) {
        return atividade != null && atividade.getIdoso() != null ? valorOuTraco(atividade.getIdoso().getNome()) : "--";
    }

    private String nomeResponsavel(Atividade atividade) {
        return atividade != null && atividade.getResponsavel() != null
                ? valorOuTraco(atividade.getResponsavel().getNome())
                : "--";
    }

    private Long idosoId(Atividade atividade) {
        return atividade != null && atividade.getIdoso() != null ? atividade.getIdoso().getId() : null;
    }

    private String formatarHorario(LocalTime horario) {
        return horario != null ? HORARIO_FORMATTER.format(horario) : "--:--";
    }

    private String formatarData(LocalDate data) {
        return data != null ? DATA_FORMATTER.format(data) : "--/--/----";
    }

    private String valorOuTraco(String texto) {
        return texto != null && !texto.isBlank() ? texto : "--";
    }

    private void setSectionVisible(VBox section, boolean visible) {
        if (section == null) {
            return;
        }
        section.setVisible(visible);
        section.setManaged(visible);
    }

    private void setControlVisible(Button button, boolean visible) {
        if (button == null) {
            return;
        }
        button.setVisible(visible);
        button.setManaged(visible);
    }

    private TableCell<Atividade, String> criarCelula(Pos alinhamento) {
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

    private TableCell<Atividade, String> criarCelulaStatus() {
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
                setAlignment(Pos.CENTER);
                String cor = "Realizada".equals(item) ? "#059669" : "#d97706";
                setStyle("-fx-text-fill: " + cor + "; -fx-font-weight: 700;");
            }
        };
    }
}
