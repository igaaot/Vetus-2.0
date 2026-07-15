package br.com.vetus.controller;

import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.StatusMedicamento;
import br.com.vetus.service.IdosoService;
import br.com.vetus.service.MedicamentoService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class MedicamentoAdmController {
    private static final Logger logger = LoggerFactory.getLogger(MedicamentoAdmController.class);
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private javafx.scene.control.ComboBox<Idoso> idosoCombo;
    @FXML private TextField nomeField;
    @FXML private TextField dosagemField;
    @FXML private DatePicker dataInicioPicker;
    @FXML private TextField horarioInicialField;
    @FXML private TextField intervaloHorasField;
    @FXML private TextArea observacoesField;
    @FXML private Label resumoCadastroLabel;
    @FXML private Label descricaoModuloLabel;
    @FXML private VBox cadastroMedicamentoCard;

    @FXML private TableView<Medicamento> medicamentosTable;
    @FXML private TableColumn<Medicamento, String> colCadastroIdoso;
    @FXML private TableColumn<Medicamento, String> colCadastroMedicamento;
    @FXML private TableColumn<Medicamento, String> colCadastroDosagem;
    @FXML private TableColumn<Medicamento, String> colCadastroHorario;
    @FXML private TableColumn<Medicamento, String> colCadastroStatus;
    @FXML private HBox acoesCadastroBox;
    @FXML private Button salvarMedicamentoButton;
    @FXML private Button editarMedicamentoButton;
    @FXML private Button inativarMedicamentoButton;
    @FXML private Button cancelarEdicaoButton;

    @FXML private TableView<AdministracaoMedicamento> medicamentosDiaTable;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHorario;
    @FXML private TableColumn<AdministracaoMedicamento, String> colIdoso;
    @FXML private TableColumn<AdministracaoMedicamento, String> colMedicamento;
    @FXML private TableColumn<AdministracaoMedicamento, String> colStatus;
    @FXML private TableColumn<AdministracaoMedicamento, String> colResponsavel;
    @FXML private DatePicker dataFiltro;
    @FXML private Label administracaoTituloLabel;
    @FXML private Label administracaoResumoLabel;
    @FXML private HBox acoesAdministracaoBox;

    @FXML private TableView<AdministracaoMedicamento> historicoTable;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoData;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoIdoso;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoMedicamento;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoHorarioPrevisto;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoHorarioReal;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoStatus;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoMotivo;
    @FXML private TableColumn<AdministracaoMedicamento, String> colHistoricoResponsavel;

    private final MedicamentoService medicamentoService = new MedicamentoService();
    private final IdosoService idosoService = new IdosoService();
    private Medicamento medicamentoEmEdicao;

    @FXML
    public void initialize() {
        configurarFormulario();
        configurarTabelaCadastros();
        configurarTabelaAdministracao();
        configurarTabelaHistorico();
        configurarVisibilidadePorPerfil();
        carregarDadosIniciais();
    }

    private void configurarFormulario() {
        dataFiltro.setValue(LocalDate.now());
        dataFiltro.setOnAction(event -> carregarAdministracoesDia());
        dataInicioPicker.setValue(LocalDate.now());
        atualizarEstadoAcoesCadastro();
    }

    private void configurarVisibilidadePorPerfil() {
        boolean podeCadastrarMedicamento = SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA);
        boolean podeAdministrarMedicamento = SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO);
        boolean perfilAdmin = SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR);

        definirVisibilidade(cadastroMedicamentoCard, podeCadastrarMedicamento);
        definirVisibilidade(acoesAdministracaoBox, podeAdministrarMedicamento);
        definirVisibilidade(acoesCadastroBox, podeCadastrarMedicamento);

        if (podeCadastrarMedicamento) {
            descricaoModuloLabel.setText("Cadastre medicamentos por idoso, acompanhe cada dose do dia e consulte o historico completo.");
            administracaoTituloLabel.setText("Pendencias do Dia");
            administracaoResumoLabel.setText("Acompanhe somente as doses ainda pendentes do dia. A recepcao nao realiza a marcacao de tomado ou recusado.");
            return;
        }

        if (podeAdministrarMedicamento) {
            descricaoModuloLabel.setText("Acompanhe cada dose do dia, marque a administracao dentro da janela permitida e consulte o historico completo.");
            administracaoTituloLabel.setText("Administracao do Dia");
            administracaoResumoLabel.setText("A marcacao e permitida da 1 hora antes ate 30 minutos depois de cada dose prevista. Doses atrasadas ainda podem ser resolvidas na tela e doses erradas do dia podem ser canceladas com motivo.");
            return;
        }

        if (perfilAdmin) {
            descricaoModuloLabel.setText("Consulte os medicamentos cadastrados, acompanhe a agenda do dia e revise o historico de administracoes.");
            administracaoTituloLabel.setText("Agenda do Dia");
            administracaoResumoLabel.setText("Visualizacao gerencial da agenda de medicamentos sem acoes de cadastro ou marcacao.");
        }
    }

    private void configurarTabelaCadastros() {
        medicamentosTable.setPlaceholder(new Label("Nenhum medicamento cadastrado."));
        medicamentosTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colCadastroIdoso.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeIdoso(cellData.getValue())));
        colCadastroMedicamento.setCellValueFactory(cellData ->
                new SimpleStringProperty(valorOuTraco(cellData.getValue() != null ? cellData.getValue().getNome() : null)));
        colCadastroDosagem.setCellValueFactory(cellData ->
                new SimpleStringProperty(valorOuTraco(cellData.getValue() != null ? cellData.getValue().getDosagem() : null)));
        colCadastroHorario.setCellValueFactory(cellData ->
                new SimpleStringProperty(medicamentoService.descreverProgramacao(cellData.getValue())));
        colCadastroStatus.setCellValueFactory(cellData ->
                new SimpleStringProperty(traduzirStatusCadastro(cellData.getValue())));

        colCadastroIdoso.setCellFactory(column -> criarCelulaCadastro(Pos.CENTER_LEFT));
        colCadastroMedicamento.setCellFactory(column -> criarCelulaCadastro(Pos.CENTER_LEFT));
        colCadastroDosagem.setCellFactory(column -> criarCelulaCadastro(Pos.CENTER));
        colCadastroHorario.setCellFactory(column -> criarCelulaCadastro(Pos.CENTER_LEFT));
        colCadastroStatus.setCellFactory(column -> new TableCell<>() {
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
                String cor = "Ativo".equals(item) ? "#059669" : "#64748b";
                setStyle("-fx-text-fill: " + cor + "; -fx-font-weight: 800;");
            }
        });

        medicamentosTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) ->
                atualizarEstadoAcoesCadastro());
        medicamentosTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(Medicamento item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                    return;
                }
                if (Boolean.FALSE.equals(item.getAtivo())) {
                    setStyle("-fx-background-color: rgba(100,116,139,0.10);");
                } else {
                    setStyle("");
                }
            }
        });
    }

    private void configurarTabelaAdministracao() {
        medicamentosDiaTable.setPlaceholder(new Label("Nenhuma administracao para a data selecionada."));
        medicamentosDiaTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colHorario.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarHorario(horarioPrevisto(cellData.getValue()))));
        colIdoso.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeIdoso(cellData.getValue() != null ? cellData.getValue().getMedicamento() : null)));
        colMedicamento.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeMedicamento(cellData.getValue())));
        colStatus.setCellValueFactory(cellData ->
                new SimpleStringProperty(traduzirStatus(cellData.getValue() != null ? cellData.getValue().getStatus() : null)));
        colResponsavel.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeResponsavel(cellData.getValue())));

        colHorario.setCellFactory(column -> criarCelulaAdministracao(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelulaAdministracao(Pos.CENTER_LEFT));
        colMedicamento.setCellFactory(column -> criarCelulaAdministracao(Pos.CENTER_LEFT));
        colResponsavel.setCellFactory(column -> criarCelulaAdministracao(Pos.CENTER_LEFT));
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
                String cor = switch (item) {
                    case "Atrasado" -> "#e11d48";
                    case "Pendente" -> "#d97706";
                    case "Tomado" -> "#059669";
                    case "Cancelado" -> "#7c3aed";
                    case "Recusado" -> "#475569";
                    default -> "#1d4ed8";
                };
                setStyle("-fx-text-fill: " + cor + "; -fx-font-weight: 700;");
            }
        });

        medicamentosDiaTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(AdministracaoMedicamento item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                    return;
                }
                if (item.getStatus() == StatusMedicamento.ATRASADO) {
                    setStyle("-fx-background-color: rgba(244,63,94,0.12);");
                } else if (item.getStatus() == StatusMedicamento.CANCELADO) {
                    setStyle("-fx-background-color: rgba(124,58,237,0.10);");
                } else {
                    setStyle("");
                }
            }
        });
    }

    private void configurarTabelaHistorico() {
        historicoTable.setPlaceholder(new Label("Nenhum registro de historico encontrado."));
        historicoTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colHistoricoData.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarData(cellData.getValue() != null ? cellData.getValue().getData() : null)));
        colHistoricoIdoso.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeIdoso(cellData.getValue() != null ? cellData.getValue().getMedicamento() : null)));
        colHistoricoMedicamento.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeMedicamento(cellData.getValue())));
        colHistoricoHorarioPrevisto.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarHorario(horarioPrevisto(cellData.getValue()))));
        colHistoricoHorarioReal.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarHorario(cellData.getValue() != null ? cellData.getValue().getHorarioReal() : null)));
        colHistoricoStatus.setCellValueFactory(cellData ->
                new SimpleStringProperty(traduzirStatus(cellData.getValue() != null ? cellData.getValue().getStatus() : null)));
        colHistoricoMotivo.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarJustificativaHistorico(cellData.getValue())));
        colHistoricoResponsavel.setCellValueFactory(cellData ->
                new SimpleStringProperty(nomeResponsavel(cellData.getValue())));

        colHistoricoData.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER));
        colHistoricoIdoso.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER_LEFT));
        colHistoricoMedicamento.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER_LEFT));
        colHistoricoHorarioPrevisto.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER));
        colHistoricoHorarioReal.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER));
        colHistoricoStatus.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER));
        colHistoricoMotivo.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER_LEFT));
        colHistoricoResponsavel.setCellFactory(column -> criarCelulaHistorico(Pos.CENTER_LEFT));
    }

    private void carregarDadosIniciais() {
        carregarIdosos();
        carregarMedicamentos();
        carregarAdministracoesDia();
        carregarHistorico();
    }

    private void carregarIdosos() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            return;
        }
        List<Idoso> idosos = idosoService.listarTodos();
        idosoCombo.setItems(FXCollections.observableArrayList(idosos));
        if (!idosos.isEmpty() && idosoCombo.getValue() == null) {
            idosoCombo.getSelectionModel().selectFirst();
        }
        resumoCadastroLabel.setText(idosos.isEmpty()
                ? "Cadastre um idoso antes de vincular medicamentos."
                : idosos.size() + " idoso(s) disponivel(is) para vinculo.");
    }

    private void carregarMedicamentos() {
        List<Medicamento> medicamentos = medicamentoService.listarTodos();
        medicamentosTable.setItems(FXCollections.observableArrayList(medicamentos));
        medicamentosTable.refresh();
        atualizarResumoCadastros(medicamentos);
        atualizarEstadoAcoesCadastro();
    }

    private void carregarAdministracoesDia() {
        try {
            LocalDate data = dataFiltro.getValue() != null ? dataFiltro.getValue() : LocalDate.now();
            List<AdministracaoMedicamento> lista = medicamentoService.listarAdministracoesPorData(data);
            if (SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
                lista = lista.stream()
                        .filter(this::isPendenteParaRecepcao)
                        .collect(Collectors.toList());
            }
            medicamentosDiaTable.setItems(FXCollections.observableArrayList(lista));
            medicamentosDiaTable.refresh();
            logger.debug("Medicamentos do dia carregados: {} registros", lista.size());
        } catch (Exception e) {
            logger.error("Erro ao carregar medicamentos do dia: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel carregar a administracao de medicamentos.");
        }
    }

    private void carregarHistorico() {
        try {
            List<AdministracaoMedicamento> lista = medicamentoService.listarHistoricoAdministracoes();
            historicoTable.setItems(FXCollections.observableArrayList(lista));
            historicoTable.refresh();
        } catch (Exception e) {
            logger.error("Erro ao carregar historico de medicamentos: {}", e.getMessage(), e);
        }
    }

    @FXML
    private void handleSalvarMedicamento() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas a recepcao pode cadastrar medicamentos.");
            return;
        }
        try {
            Medicamento medicamento = criarMedicamentoFormulario();
            boolean editando = medicamentoEmEdicao != null;
            if (editando) {
                medicamento.setId(medicamentoEmEdicao.getId());
                medicamentoService.atualizarMedicamento(medicamento);
            } else {
                medicamentoService.cadastrarMedicamento(medicamento);
            }
            encerrarEdicao();
            carregarMedicamentos();
            carregarAdministracoesDia();
            carregarHistorico();
            AlertUtil.showInfo("Sucesso", editando
                    ? "Medicamento atualizado com sucesso."
                    : "Medicamento cadastrado com sucesso.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao salvar medicamento: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel salvar o medicamento.");
        }
    }

    @FXML
    private void handleEditarMedicamento() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas a recepcao pode editar medicamentos.");
            return;
        }
        Medicamento selecionado = medicamentosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Selecao", "Selecione um medicamento para editar.");
            return;
        }

        medicamentoEmEdicao = selecionado;
        preencherFormulario(medicamentoEmEdicao);
        atualizarEstadoAcoesCadastro();
    }

    @FXML
    private void handleCancelarEdicao() {
        encerrarEdicao();
    }

    @FXML
    private void handleInativarMedicamento() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas a recepcao pode alterar o status dos medicamentos.");
            return;
        }
        Medicamento selecionado = medicamentosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Selecao", "Selecione um medicamento para alterar o status.");
            return;
        }

        boolean ativando = Boolean.FALSE.equals(selecionado.getAtivo());
        String acao = ativando ? "ativar" : "inativar";
        String impacto = ativando
                ? "Ele voltara para a rotina diaria."
                : "Ele saira da rotina diaria, mas o historico sera preservado.";

        boolean confirmar = AlertUtil.showConfirmation(
                "Confirmar alteracao",
                "Deseja " + acao + " o medicamento " + valorOuTraco(selecionado.getNome())
                        + "? " + impacto);
        if (!confirmar) {
            return;
        }

        try {
            medicamentoService.ativarDesativarMedicamento(selecionado.getId());
            selecionado.setAtivo(ativando);
            if (medicamentoEmEdicao != null && medicamentoEmEdicao.getId().equals(selecionado.getId())) {
                encerrarEdicao();
            }
            carregarMedicamentos();
            selecionarMedicamento(selecionado.getId());
            carregarAdministracoesDia();
            carregarHistorico();
            AlertUtil.showInfo("Sucesso", "Medicamento " + (ativando ? "ativado" : "inativado") + " com sucesso.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao alterar status do medicamento: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel alterar o status do medicamento.");
        }
    }

    @FXML
    private void handleMarcarTomado() {
        if (!SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas a enfermagem pode marcar medicamentos como tomados.");
            return;
        }
        try {
            AdministracaoMedicamento selecionado = medicamentosDiaTable.getSelectionModel().getSelectedItem();
            boolean estavaAtrasado = selecionado != null && selecionado.getStatus() == StatusMedicamento.ATRASADO;
            String justificativaAtraso = null;
            if (estavaAtrasado) {
                Optional<String> motivo = solicitarJustificativaAtraso(selecionado);
                if (motivo.isEmpty()) {
                    return;
                }
                justificativaAtraso = motivo.get();
            }
            medicamentoService.marcarComoTomado(selecionado, justificativaAtraso);
            carregarAdministracoesDia();
            carregarHistorico();
            AlertUtil.showInfo("Sucesso", estavaAtrasado
                    ? "Medicamento atrasado resolvido como tomado."
                    : "Medicamento marcado como tomado.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao marcar medicamento como tomado: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel atualizar o status do medicamento.");
        }
    }

    @FXML
    private void handleMarcarRecusado() {
        if (!SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas a enfermagem pode marcar medicamentos como recusados.");
            return;
        }
        try {
            AdministracaoMedicamento selecionado = medicamentosDiaTable.getSelectionModel().getSelectedItem();
            boolean estavaAtrasado = selecionado != null && selecionado.getStatus() == StatusMedicamento.ATRASADO;
            medicamentoService.marcarComoRecusado(selecionado);
            carregarAdministracoesDia();
            carregarHistorico();
            AlertUtil.showInfo("Sucesso", estavaAtrasado
                    ? "Medicamento atrasado resolvido como recusado."
                    : "Medicamento marcado como recusado.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao marcar medicamento como recusado: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel atualizar o status do medicamento.");
        }
    }

    @FXML
    private void handleCancelarDose() {
        if (!SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas a enfermagem pode cancelar doses do dia.");
            return;
        }
        AdministracaoMedicamento selecionado = medicamentosDiaTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Selecao", "Selecione uma dose para cancelar.");
            return;
        }

        Optional<String> motivo = solicitarMotivoCancelamento(selecionado);
        if (motivo.isEmpty()) {
            return;
        }

        try {
            medicamentoService.cancelarDose(selecionado, motivo.get());
            carregarAdministracoesDia();
            carregarHistorico();
            AlertUtil.showInfo("Sucesso", "Dose cancelada com sucesso e mantida no historico.");
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao cancelar dose: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel cancelar a dose selecionada.");
        }
    }

    @FXML
    private void handleAtualizarListas() {
        carregarMedicamentos();
        carregarAdministracoesDia();
        carregarHistorico();
    }

    private Medicamento criarMedicamentoFormulario() {
        Medicamento medicamento = new Medicamento();
        medicamento.setIdoso(idosoCombo.getValue());
        medicamento.setNome(nomeField.getText());
        medicamento.setDosagem(dosagemField.getText());
        medicamento.setDataInicio(dataInicioPicker.getValue());
        medicamento.setHorarioPrescrito(parseHorario(horarioInicialField.getText()));
        medicamento.setIntervaloHoras(parseIntervaloHoras(intervaloHorasField.getText()));
        medicamento.setObservacoes(observacoesField.getText());
        return medicamento;
    }

    private LocalTime parseHorario(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("Informe o horario inicial do medicamento no formato HH:mm.");
        }
        try {
            return LocalTime.parse(valor.trim(), HORARIO_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Horario invalido. Use o formato HH:mm.");
        }
    }

    private Integer parseIntervaloHoras(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("O intervalo deve ser informado em horas inteiras.");
        }
    }

    private void limparFormulario() {
        nomeField.clear();
        dosagemField.clear();
        dataInicioPicker.setValue(LocalDate.now());
        horarioInicialField.clear();
        intervaloHorasField.clear();
        observacoesField.clear();
        if (idosoCombo.getItems() != null && !idosoCombo.getItems().isEmpty()) {
            idosoCombo.getSelectionModel().selectFirst();
        }
    }

    private void preencherFormulario(Medicamento medicamento) {
        if (medicamento == null) {
            return;
        }
        selecionarIdoso(medicamento.getIdoso());
        nomeField.setText(medicamento.getNome());
        dosagemField.setText(medicamento.getDosagem());
        dataInicioPicker.setValue(medicamento.getDataInicio());
        horarioInicialField.setText(formatarHorario(medicamento.getHorarioPrescrito()));
        intervaloHorasField.setText(medicamento.getIntervaloHoras() != null
                ? String.valueOf(medicamento.getIntervaloHoras())
                : "");
        observacoesField.setText(medicamento.getObservacoes() != null ? medicamento.getObservacoes() : "");
    }

    private void selecionarIdoso(Idoso idoso) {
        if (idoso == null || idosoCombo.getItems() == null) {
            return;
        }
        for (Idoso item : idosoCombo.getItems()) {
            if (item != null && item.getId() != null && item.getId().equals(idoso.getId())) {
                idosoCombo.getSelectionModel().select(item);
                return;
            }
        }
        idosoCombo.getSelectionModel().clearSelection();
    }

    private void selecionarMedicamento(Long medicamentoId) {
        if (medicamentoId == null || medicamentosTable.getItems() == null) {
            return;
        }
        for (Medicamento item : medicamentosTable.getItems()) {
            if (item != null && medicamentoId.equals(item.getId())) {
                medicamentosTable.getSelectionModel().select(item);
                medicamentosTable.scrollTo(item);
                medicamentosTable.refresh();
                atualizarEstadoAcoesCadastro();
                return;
            }
        }
    }

    private void encerrarEdicao() {
        medicamentoEmEdicao = null;
        limparFormulario();
        medicamentosTable.getSelectionModel().clearSelection();
        atualizarEstadoAcoesCadastro();
    }

    private void atualizarResumoCadastros(List<Medicamento> medicamentos) {
        if (resumoCadastroLabel == null) {
            return;
        }

        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            resumoCadastroLabel.setText("");
            return;
        }

        long ativos = medicamentos.stream().filter(med -> !Boolean.FALSE.equals(med.getAtivo())).count();
        long inativos = medicamentos.size() - ativos;
        resumoCadastroLabel.setText(medicamentos.isEmpty()
                ? "Nenhum medicamento cadastrado ate agora."
                : ativos + " ativo(s) e " + inativos + " inativo(s) no cadastro.");
    }

    private void atualizarEstadoAcoesCadastro() {
        boolean podeCadastrar = SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA);
        Medicamento selecionado = medicamentosTable != null ? medicamentosTable.getSelectionModel().getSelectedItem() : null;
        boolean editando = medicamentoEmEdicao != null;

        if (salvarMedicamentoButton != null) {
            salvarMedicamentoButton.setText(editando ? "SALVAR ALTERACOES" : "SALVAR MEDICAMENTO");
        }
        if (editarMedicamentoButton != null) {
            editarMedicamentoButton.setDisable(!podeCadastrar || selecionado == null);
        }
        if (inativarMedicamentoButton != null) {
            inativarMedicamentoButton.setDisable(!podeCadastrar || selecionado == null);
            inativarMedicamentoButton.setText(selecionado != null && Boolean.FALSE.equals(selecionado.getAtivo())
                    ? "ATIVAR SELECIONADO"
                    : "INATIVAR SELECIONADO");
        }
        if (cancelarEdicaoButton != null) {
            cancelarEdicaoButton.setDisable(!podeCadastrar || !editando);
        }
        if (resumoCadastroLabel != null && podeCadastrar && editando && medicamentoEmEdicao != null) {
            resumoCadastroLabel.setText("Editando " + valorOuTraco(medicamentoEmEdicao.getNome())
                    + " para o idoso " + nomeIdoso(medicamentoEmEdicao) + ".");
        }
    }

    private String traduzirStatus(StatusMedicamento status) {
        if (status == null) {
            return "Pendente";
        }
        return switch (status) {
            case TOMADO -> "Tomado";
            case ATRASADO -> "Atrasado";
            case RECUSADO -> "Recusado";
            case CANCELADO -> "Cancelado";
            case PENDENTE -> "Pendente";
        };
    }

    private String traduzirStatusCadastro(Medicamento medicamento) {
        return medicamento != null && Boolean.FALSE.equals(medicamento.getAtivo()) ? "Inativo" : "Ativo";
    }

    private String nomeIdoso(Medicamento medicamento) {
        return medicamento != null && medicamento.getIdoso() != null
                ? valorOuTraco(medicamento.getIdoso().getNome())
                : "--";
    }

    private String nomeMedicamento(AdministracaoMedicamento administracao) {
        Medicamento medicamento = administracao != null ? administracao.getMedicamento() : null;
        if (medicamento == null) {
            return "--";
        }
        String nome = valorOuTraco(medicamento.getNome());
        String dosagem = valorOuTraco(medicamento.getDosagem());
        return nome + " - " + dosagem;
    }

    private LocalTime horarioPrevisto(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return null;
        }
        if (administracao.getHorarioPrevisto() != null) {
            return administracao.getHorarioPrevisto();
        }
        return administracao.getMedicamento() != null ? administracao.getMedicamento().getHorarioPrescrito() : null;
    }

    private String nomeResponsavel(AdministracaoMedicamento administracao) {
        return administracao != null && administracao.getResponsavel() != null
                ? valorOuTraco(administracao.getResponsavel().getNome())
                : "--";
    }

    private boolean isPendenteParaRecepcao(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return false;
        }
        return administracao.getStatus() != StatusMedicamento.TOMADO
                && administracao.getStatus() != StatusMedicamento.RECUSADO
                && administracao.getStatus() != StatusMedicamento.CANCELADO;
    }

    private Optional<String> solicitarMotivoCancelamento(AdministracaoMedicamento administracao) {
        return solicitarJustificativaAdministracao(
                "Cancelar dose",
                "Cancelar dose prevista para " + formatarHorario(horarioPrevisto(administracao)),
                "Motivo:",
                "Ex.: dose gerada errada, medico suspendeu hoje, duplicidade...");
    }

    private Optional<String> solicitarJustificativaAtraso(AdministracaoMedicamento administracao) {
        return solicitarJustificativaAdministracao(
                "Tomado com atraso",
                "Informe o motivo do atraso da dose prevista para " + formatarHorario(horarioPrevisto(administracao)),
                "Justificativa:",
                "Ex.: idoso estava em atendimento, ausente, recusou no horario...");
    }

    private Optional<String> solicitarJustificativaAdministracao(String titulo,
                                                                 String cabecalho,
                                                                 String rotulo,
                                                                 String placeholder) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(titulo);
        dialog.setHeaderText(cabecalho);
        dialog.setContentText(rotulo);
        dialog.getEditor().setPromptText(placeholder);
        AlertUtil.applyDialogIcon(dialog);
        Optional<String> resultado = dialog.showAndWait();
        if (resultado.isEmpty()) {
            return Optional.empty();
        }
        String justificativa = resultado.get() != null ? resultado.get().trim() : "";
        if (justificativa.isEmpty()) {
            AlertUtil.showWarning("Validacao", "Informe a justificativa.");
            return Optional.empty();
        }
        return Optional.of(justificativa);
    }

    private String formatarJustificativaHistorico(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return "--";
        }
        String motivo = administracao.getMotivoCancelamento();
        return motivo != null && !motivo.isBlank() ? motivo : "--";
    }

    private String formatarHorario(LocalTime horario) {
        return horario != null ? HORARIO_FORMATTER.format(horario) : "--:--";
    }

    private String formatarData(LocalDate data) {
        return data != null ? DATA_FORMATTER.format(data) : "--/--/----";
    }

    private String valorOuTraco(String valor) {
        return valor != null && !valor.isBlank() ? valor : "--";
    }

    private TableCell<Medicamento, String> criarCelulaCadastro(Pos alinhamento) {
        return criarCelulaBase(alinhamento);
    }

    private TableCell<AdministracaoMedicamento, String> criarCelulaAdministracao(Pos alinhamento) {
        return criarCelulaBase(alinhamento);
    }

    private TableCell<AdministracaoMedicamento, String> criarCelulaHistorico(Pos alinhamento) {
        return criarCelulaBase(alinhamento);
    }

    private <T> TableCell<T, String> criarCelulaBase(Pos alinhamento) {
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

    private void definirVisibilidade(javafx.scene.Node node, boolean visivel) {
        if (node == null) {
            return;
        }
        node.setVisible(visivel);
        node.setManaged(visivel);
    }
}
