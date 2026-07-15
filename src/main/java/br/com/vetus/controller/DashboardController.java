package br.com.vetus.controller;

import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Atividade;
import br.com.vetus.model.DashboardAgendaItem;
import br.com.vetus.model.DashboardNotificacao;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
import br.com.vetus.model.StatusMedicamento;
import br.com.vetus.model.Usuario;
import br.com.vetus.service.AtividadeService;
import br.com.vetus.service.IdosoService;
import br.com.vetus.service.MedicamentoService;
import br.com.vetus.service.QuartoService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.NavigationUtil;
import br.com.vetus.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DashboardController {
    private static final Logger logger = LoggerFactory.getLogger(DashboardController.class);
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static DashboardController instanciaAtual;

    @FXML private Label perfilLabel;
    @FXML private Label usuarioNomeLabel;
    @FXML private VBox menuContainer;
    @FXML private Label tituloPaginaLabel;
    @FXML private StackPane conteudoPrincipal;
    @FXML private Label quartosOcupadosLabel;
    @FXML private Label totalIdososLabel;
    @FXML private Label medicamentosAtrasadosLabel;
    @FXML private TableView<DashboardAgendaItem> atividadesDiaTable;
    @FXML private TableColumn<DashboardAgendaItem, String> colHorario;
    @FXML private TableColumn<DashboardAgendaItem, String> colIdoso;
    @FXML private TableColumn<DashboardAgendaItem, String> colDescricao;
    @FXML private TableColumn<DashboardAgendaItem, String> colStatus;
    @FXML private Button btnNotificacoes;
    @FXML private Button btnAgendaCompleta;

    private final QuartoService quartoService = new QuartoService();
    private final IdosoService idosoService = new IdosoService();
    private final MedicamentoService medicamentoService = new MedicamentoService();
    private final AtividadeService atividadeService = new AtividadeService();
    private Node dashboardContent;
    private List<DashboardAgendaItem> agendaCompletaAtual = List.of();
    private List<DashboardNotificacao> notificacoesAtuais = List.of();

    @FXML
    public void initialize() {
        instanciaAtual = this;
        configurarTabelaAgenda();

        Usuario usuario = SessionManager.getUsuarioLogado();
        if (usuario != null) {
            perfilLabel.setText(usuario.getPerfil().name());
            usuarioNomeLabel.setText(usuario.getNome());
            configurarMenu(usuario.getPerfil());
            recarregarDashboard();
        }
        if (conteudoPrincipal.getChildren().size() > 0) {
            dashboardContent = conteudoPrincipal.getChildren().get(0);
        }
    }

    private void configurarTabelaAgenda() {
        atividadesDiaTable.setPlaceholder(new Label("Nenhuma atividade programada para hoje."));
        atividadesDiaTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colHorario.setCellValueFactory(cellData ->
                new SimpleStringProperty(formatarHorario(cellData.getValue().getHorario())));
        colIdoso.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getIdoso()));
        colDescricao.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDescricao()));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));

        colHorario.setCellFactory(column -> criarCelulaTexto(Pos.CENTER));
        colIdoso.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
        colDescricao.setCellFactory(column -> criarCelulaTexto(Pos.CENTER_LEFT));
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
                    case "Realizada", "Tomado" -> "#059669";
                    case "Cancelado" -> "#7c3aed";
                    default -> "#1d4ed8";
                };
                setStyle("-fx-text-fill: " + cor + "; -fx-font-weight: 700;");
            }
        });
    }

    private void recarregarDashboard() {
        carregarDadosDashboard();
        carregarAgendaDoDia();
        carregarNotificacoes();
    }

    private void carregarDadosDashboard() {
        try {
            long quartosOcupados = quartoService.contarQuartosOcupados();
            long totalIdosos = idosoService.contarIdosos();
            long medAtrasados = medicamentoService.contarAtrasados();

            quartosOcupadosLabel.setText(String.format("%02d", quartosOcupados));
            totalIdososLabel.setText(String.format("%02d", totalIdosos));
            medicamentosAtrasadosLabel.setText(String.format("%02d", medAtrasados));

            logger.debug("Dados do dashboard carregados: quartosOcupados={}, idosos={}, atrasados={}",
                    quartosOcupados, totalIdosos, medAtrasados);
        } catch (Exception e) {
            logger.error("Erro ao carregar dados do dashboard: {}", e.getMessage(), e);
        }
    }

    private void carregarAgendaDoDia() {
        try {
            agendaCompletaAtual = montarAgendaDoDia();
            atividadesDiaTable.setItems(FXCollections.observableArrayList(
                    agendaCompletaAtual.stream().limit(8).toList()));
            atividadesDiaTable.refresh();
        } catch (Exception e) {
            logger.error("Erro ao carregar agenda do dia: {}", e.getMessage(), e);
            atividadesDiaTable.setItems(FXCollections.observableArrayList());
            atividadesDiaTable.setPlaceholder(new Label("Nao foi possivel carregar a agenda de hoje."));
        }
    }

    private void carregarNotificacoes() {
        try {
            notificacoesAtuais = montarNotificacoes();
            if (btnNotificacoes != null) {
                btnNotificacoes.setText(notificacoesAtuais.isEmpty()
                        ? "Notificacoes"
                        : "Notificacoes (" + notificacoesAtuais.size() + ")");
            }
        } catch (Exception e) {
            logger.error("Erro ao carregar notificacoes: {}", e.getMessage(), e);
            notificacoesAtuais = List.of();
        }
    }

    private List<DashboardAgendaItem> montarAgendaDoDia() {
        LocalDate hoje = LocalDate.now();
        List<DashboardAgendaItem> agenda = new ArrayList<>();

        List<Atividade> atividadesHoje = atividadeService.listarPorData(hoje);
        for (Atividade atividade : atividadesHoje) {
            agenda.add(new DashboardAgendaItem(
                    atividade.getHorario(),
                    atividade.getIdoso() != null ? atividade.getIdoso().getNome() : "Sem idoso",
                    atividade.getDescricao(),
                    atividade.isRealizada() ? "Realizada" : "Pendente",
                    "Atividade"));
        }

        List<AdministracaoMedicamento> administracoesHoje = medicamentoService.listarAdministracoesPorData(hoje);
        for (AdministracaoMedicamento administracao : administracoesHoje) {
            if (administracao == null || administracao.getMedicamento() == null || administracao.getMedicamento().getIdoso() == null) {
                continue;
            }
            String status = administracao != null
                    ? traduzirStatusMedicamento(administracao.getStatus())
                    : "Pendente";
            agenda.add(new DashboardAgendaItem(
                    horarioMedicamento(administracao),
                    administracao.getMedicamento().getIdoso().getNome(),
                    "Medicamento: " + administracao.getMedicamento().getNome() + " ("
                            + administracao.getMedicamento().getDosagem() + ")",
                    status,
                    "Medicamento"));
        }

        agenda.sort(Comparator.comparing(DashboardAgendaItem::getHorario, Comparator.nullsLast(LocalTime::compareTo))
                .thenComparing(DashboardAgendaItem::getIdoso));
        return agenda;
    }

    private List<DashboardNotificacao> montarNotificacoes() {
        List<DashboardNotificacao> notificacoes = new ArrayList<>();

        long medicamentosAtrasados = medicamentoService.contarAtrasados();
        if (medicamentosAtrasados > 0) {
            notificacoes.add(new DashboardNotificacao(
                    "Medicamentos com atraso",
                    medicamentosAtrasados + " administracao(oes) de medicamento estao marcadas como atrasadas hoje.",
                    "Alta"));
        }

        long idososSemQuarto = idosoService.listarSemQuarto().size();
        if (idososSemQuarto > 0) {
            notificacoes.add(new DashboardNotificacao(
                    "Idosos sem acomodacao",
                    idososSemQuarto + " idoso(s) ainda estao sem quarto vinculado.",
                    "Alta"));
        }

        long quartosInativos = quartoService.listarTodos().stream().filter(quarto -> !quarto.isAtivo()).count();
        if (quartosInativos > 0) {
            notificacoes.add(new DashboardNotificacao(
                    "Quartos inativos",
                    quartosInativos + " quarto(s) estao inativos e podem limitar novas acomodacoes.",
                    "Media"));
        }

        List<DashboardAgendaItem> agenda = agendaCompletaAtual.isEmpty() ? montarAgendaDoDia() : agendaCompletaAtual;
        long pendenciasAgenda = agenda.stream()
                .filter(item -> "Pendente".equals(item.getStatus()) || "Atrasado".equals(item.getStatus()))
                .count();
        if (pendenciasAgenda > 0) {
            notificacoes.add(new DashboardNotificacao(
                    "Pendencias na agenda do dia",
                    pendenciasAgenda + " item(ns) da agenda de hoje exigem acompanhamento.",
                    "Media"));
        }

        if (notificacoes.isEmpty()) {
            notificacoes.add(new DashboardNotificacao(
                    "Painel em dia",
                    "Nao ha alertas criticos no momento. O dashboard esta sem pendencias relevantes.",
                    "Info"));
        }

        return notificacoes;
    }

    private void configurarMenu(PerfilUsuario perfil) {
        menuContainer.getChildren().clear();

        adicionarBotaoMenu("Dashboard", null);

        switch (perfil) {
            case ADMINISTRADOR -> {
                adicionarBotaoMenu("Usuarios", "usuarios");
                adicionarBotaoMenu("Quartos", "quartos");
                adicionarBotaoMenu("Idosos", "idosos");
                adicionarBotaoMenu("Familiares", "familiares");
                adicionarBotaoMenu("Medicamentos", "medicamentos_adm");
                adicionarBotaoMenu("Atividades", "atividades");
                adicionarBotaoMenu("Ocorrencias", "ocorrencias");
                adicionarBotaoMenu("Historico Diario", "historico-diario");
                adicionarBotaoMenu("Relatorios", "relatorios");
            }
            case RECEPCIONISTA -> {
                adicionarBotaoMenu("Quartos", "quartos");
                adicionarBotaoMenu("Idosos", "idosos");
                adicionarBotaoMenu("Familiares", "familiares");
                adicionarBotaoMenu("Medicamentos", "medicamentos_adm");
                adicionarBotaoMenu("Atividades", "atividades");
            }
            case ENFERMEIRO -> {
                adicionarBotaoMenu("Quartos", "quartos");
                adicionarBotaoMenu("Medicamentos", "medicamentos_adm");
                adicionarBotaoMenu("Atividades", "atividades");
                adicionarBotaoMenu("Ocorrencias", "ocorrencias");
                adicionarBotaoMenu("Historico Diario", "historico-diario");
                adicionarBotaoMenu("Idosos", "idosos");
                adicionarBotaoMenu("Familiares", "familiares");
            }
        }
    }

    private void adicionarBotaoMenu(String texto, String fxml) {
        Button btn = new Button(texto);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("button");
        btn.setOnAction(e -> {
            tituloPaginaLabel.setText(texto);
            if (fxml == null) {
                mostrarDashboard();
            } else {
                carregarConteudo(fxml);
            }
        });
        menuContainer.getChildren().add(btn);
    }

    private void mostrarDashboard() {
        if (dashboardContent != null) {
            conteudoPrincipal.getChildren().clear();
            conteudoPrincipal.getChildren().add(dashboardContent);
            recarregarDashboard();
        }
    }

    private void carregarConteudo(String fxml) {
        try {
            URL resource = getClass().getResource("/br/com/vetus/view/" + fxml + ".fxml");
            if (resource == null) {
                throw new IOException("Recurso FXML nao encontrado: " + fxml);
            }
            Node content = FXMLLoader.load(resource);
            conteudoPrincipal.getChildren().clear();
            conteudoPrincipal.getChildren().add(content);
            logger.info("Conteudo carregado: {}", fxml);
        } catch (Exception e) {
            logger.error("Erro ao carregar conteudo {}: {}", fxml, e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel carregar a tela: " + fxml);
        }
    }

    public static boolean abrirModulo(String titulo, String fxml) {
        if (instanciaAtual == null) {
            return false;
        }
        instanciaAtual.abrirModuloInterno(titulo, fxml);
        return true;
    }

    private void abrirModuloInterno(String titulo, String fxml) {
        tituloPaginaLabel.setText(titulo != null ? titulo : "Dashboard");
        if (fxml == null) {
            mostrarDashboard();
        } else {
            carregarConteudo(fxml);
        }
    }

    @FXML
    private void handleNotificacoes() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/dashboard-notificacoes.fxml"));
            DialogPane dialogPane = loader.load();
            DashboardNotificacoesController controller = loader.getController();
            controller.configurar(notificacoesAtuais);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Central de Notificacoes");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialogPane.getButtonTypes().setAll(new ButtonType("Fechar", ButtonBar.ButtonData.OK_DONE));
            dialogPane.setPrefWidth(780);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);
            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Nao foi possivel abrir as notificacoes.");
        }
    }

    @FXML
    private void handleAgendaCompleta() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/dashboard-agenda.fxml"));
            DialogPane dialogPane = loader.load();
            DashboardAgendaController controller = loader.getController();
            controller.configurar(agendaCompletaAtual);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Agenda Completa do Dia");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);
            dialogPane.getButtonTypes().setAll(new ButtonType("Fechar", ButtonBar.ButtonData.OK_DONE));
            dialogPane.setPrefWidth(840);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);
            dialog.showAndWait();
        } catch (IOException e) {
            AlertUtil.showError("Erro", "Nao foi possivel abrir a agenda completa.");
        }
    }

    @FXML
    private void handleLogout() {
        SessionManager.logout();
        instanciaAtual = null;
        NavigationUtil.navigate("login");
    }

    private TableCell<DashboardAgendaItem, String> criarCelulaTexto(Pos alinhamento) {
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

    private String traduzirStatusMedicamento(StatusMedicamento status) {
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

    private String formatarHorario(LocalTime horario) {
        return horario != null ? HORARIO_FORMATTER.format(horario) : "--:--";
    }

    private LocalTime horarioMedicamento(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return null;
        }
        if (administracao.getHorarioPrevisto() != null) {
            return administracao.getHorarioPrevisto();
        }
        return administracao.getMedicamento() != null
                ? administracao.getMedicamento().getHorarioPrescrito()
                : null;
    }
}
