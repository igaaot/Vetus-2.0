package br.com.vetus.controller;

import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
import br.com.vetus.service.IdosoService;
import br.com.vetus.service.QuartoService;
import br.com.vetus.util.AlertUtil;
import br.com.vetus.util.AtividadeNavegacaoContext;
import br.com.vetus.util.FormMaskUtil;
import br.com.vetus.util.SessionManager;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class QuartoController {
    private static final Logger logger = LoggerFactory.getLogger(QuartoController.class);
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TableView<Quarto> quartosTable;
    @FXML private TableColumn<Quarto, String> colNumero;
    @FXML private TableColumn<Quarto, Integer> colCapacidade;
    @FXML private TableColumn<Quarto, Integer> colOcupacao;
    @FXML private TableColumn<Quarto, String> colStatus;

    @FXML private VBox formContainer;
    @FXML private Label formTitulo;
    @FXML private TextField numeroField;
    @FXML private TextField capacidadeField;

    @FXML private Label quartoSelecionadoTituloLabel;
    @FXML private Label quartoSituacaoLabel;
    @FXML private Label quartoOcupacaoValorLabel;
    @FXML private Label quartoCapacidadeValorLabel;
    @FXML private Label quartoDisponibilidadeValorLabel;
    @FXML private Label idososQuartoTitulo;
    @FXML private Label idososResumoLabel;

    @FXML private ListView<Idoso> idososQuartoList;

    @FXML private Label idosoSelecionadoTituloLabel;
    @FXML private Label idosoResumoLabel;
    @FXML private Label idosoCpfLabel;
    @FXML private Label idosoNascimentoLabel;
    @FXML private Label idosoQuartoLabel;
    @FXML private TextArea idosoObservacoesArea;

    @FXML private Button btnNovoQuarto;
    @FXML private Button btnEditarQuarto;
    @FXML private Button btnExcluirQuarto;
    @FXML private Button btnAtivarDesativar;
    @FXML private Button btnVincularIdoso;
    @FXML private Button btnTransferirIdoso;
    @FXML private Button btnDesvincularIdoso;
    @FXML private Button btnAbrirAtividadesIdoso;
    @FXML private HBox botoesAdmin;
    @FXML private HBox botoesRecepcionista;

    private final QuartoService quartoService = new QuartoService();
    private final IdosoService idosoService = new IdosoService();

    private Quarto quartoEmEdicao;
    private boolean modoEdicao = false;

    @FXML
    public void initialize() {
        configurarTabelaQuartos();
        configurarTabelaIdosos();
        configurarSelecoes();
        configurarControleAcesso();
        ocultarFormulario();
        limparResumoQuarto();
        limparDetalhesIdoso();
        carregarQuartos();
    }

    private void configurarTabelaQuartos() {
        quartosTable.setPlaceholder(new Label("Nenhum quarto encontrado."));
        quartosTable.setEditable(false);
        quartosTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        colNumero.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getNumero()));
        colCapacidade.setCellValueFactory(cellData ->
                new SimpleIntegerProperty(cellData.getValue().getCapacidadeMaxima()).asObject());
        colOcupacao.setCellValueFactory(cellData -> {
            long ocupacao = 0;
            try {
                Long quartoId = cellData.getValue().getId();
                ocupacao = quartoId != null ? idosoService.listarPorQuarto(quartoId).size() : 0;
            } catch (Exception e) {
                logger.error("Erro ao calcular ocupacao do quarto {}: {}",
                        cellData.getValue() != null ? cellData.getValue().getNumero() : "N/A",
                        e.getMessage(), e);
            }
            return new SimpleIntegerProperty((int) ocupacao).asObject();
        });
        colStatus.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().isAtivo() ? "Ativo" : "Inativo"));

        colNumero.setCellFactory(column -> criarCelulaTextoCentralizada());
        colCapacidade.setCellFactory(column -> criarCelulaTextoCentralizada());
        colOcupacao.setCellFactory(column -> criarCelulaTextoCentralizada());
        colStatus.setCellFactory(column -> criarCelulaTextoCentralizada());
    }

    private void configurarTabelaIdosos() {
        idososQuartoList.setPlaceholder(new Label("Selecione um quarto para ver os moradores."));
        idososQuartoList.setFixedCellSize(82);
        idososQuartoList.setCellFactory(listView -> criarCelulaMorador());
    }

    private void configurarSelecoes() {
        quartosTable.getSelectionModel().selectedItemProperty().addListener((obs, antigo, atual) -> atualizarResumoQuarto(atual));
        idososQuartoList.getSelectionModel().selectedItemProperty().addListener((obs, antigo, atual) -> atualizarDetalhesIdoso(atual));
    }

    private void configurarControleAcesso() {
        boolean isAdmin = SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR);
        boolean isRecepcionista = SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA);

        if (btnNovoQuarto != null) {
            btnNovoQuarto.setVisible(isAdmin);
            btnNovoQuarto.setManaged(isAdmin);
        }
        if (botoesAdmin != null) {
            botoesAdmin.setVisible(isAdmin);
            botoesAdmin.setManaged(isAdmin);
        }
        if (botoesRecepcionista != null) {
            botoesRecepcionista.setVisible(isRecepcionista);
            botoesRecepcionista.setManaged(isRecepcionista);
        }
        if (btnTransferirIdoso != null) {
            btnTransferirIdoso.setVisible(isRecepcionista);
            btnTransferirIdoso.setManaged(isRecepcionista);
        }
        if (btnDesvincularIdoso != null) {
            btnDesvincularIdoso.setVisible(isRecepcionista);
            btnDesvincularIdoso.setManaged(isRecepcionista);
        }
    }

    private void carregarQuartos() {
        try {
            Quarto selecionadoAntes = quartosTable.getSelectionModel().getSelectedItem();
            Long idSelecionado = selecionadoAntes != null ? selecionadoAntes.getId() : null;

            List<Quarto> quartos = quartoService.listarTodos();
            quartosTable.setItems(FXCollections.observableArrayList(quartos));
            logger.info("Tela de quartos carregada com {} registro(s)", quartos.size());

            Quarto quartoParaSelecionar = null;
            if (idSelecionado != null) {
                for (Quarto q : quartos) {
                    if (idSelecionado.equals(q.getId())) {
                        quartoParaSelecionar = q;
                        break;
                    }
                }
            }
            if (quartoParaSelecionar == null && !quartos.isEmpty()) {
                quartoParaSelecionar = quartos.get(0);
            }

            quartosTable.getSelectionModel().clearSelection();
            if (quartoParaSelecionar != null) {
                quartosTable.getSelectionModel().select(quartoParaSelecionar);
            } else {
                limparResumoQuarto();
                idososQuartoList.setItems(FXCollections.observableArrayList());
                limparDetalhesIdoso();
            }

            quartosTable.refresh();
            Platform.runLater(() -> {
                quartosTable.requestLayout();
                quartosTable.layout();
                quartosTable.refresh();
            });
        } catch (Exception e) {
            logger.error("Erro ao carregar tabela de quartos: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel carregar a lista de quartos.");
        }
    }

    private void atualizarResumoQuarto(Quarto quarto) {
        if (quarto == null) {
            limparResumoQuarto();
            idososQuartoList.setItems(FXCollections.observableArrayList());
            limparDetalhesIdoso();
            return;
        }

        List<Idoso> idosos = idosoService.listarPorQuarto(quarto.getId());
        int ocupacao = idosos.size();
        int capacidade = quarto.getCapacidadeMaxima();
        int vagas = Math.max(0, capacidade - ocupacao);

        quartoSelecionadoTituloLabel.setText("Quarto " + quarto.getNumero());
        quartoSituacaoLabel.setText(quarto.isAtivo()
                ? "Quarto ativo para acompanhamento diario."
                : "Quarto inativo no momento.");
        quartoOcupacaoValorLabel.setText(String.valueOf(ocupacao));
        quartoCapacidadeValorLabel.setText(String.valueOf(capacidade));
        quartoDisponibilidadeValorLabel.setText(quarto.isAtivo()
                ? (vagas > 0 ? vagas + " vaga(s)" : "Lotado")
                : "Inativo");

        idososQuartoTitulo.setText("Moradores do quarto");
        idososResumoLabel.setText(ocupacao == 0
                ? "Nenhum idoso vinculado a este quarto."
                : ocupacao + " idoso(s) acomodado(s) neste quarto.");
        idososQuartoList.setItems(FXCollections.observableArrayList(idosos));
        idososQuartoList.refresh();

        if (!idosos.isEmpty()) {
            idososQuartoList.getSelectionModel().selectFirst();
            idososQuartoList.scrollTo(0);
        } else {
            limparDetalhesIdoso();
        }
    }

    private void limparResumoQuarto() {
        quartoSelecionadoTituloLabel.setText("Selecione um quarto");
        quartoSituacaoLabel.setText("Ao selecionar um quarto, os moradores e os atalhos de trabalho aparecem aqui.");
        quartoOcupacaoValorLabel.setText("--");
        quartoCapacidadeValorLabel.setText("--");
        quartoDisponibilidadeValorLabel.setText("--");
        idososQuartoTitulo.setText("Moradores do quarto");
        idososResumoLabel.setText("Nenhum quarto selecionado.");
    }

    private void atualizarDetalhesIdoso(Idoso idoso) {
        if (idoso == null) {
            limparDetalhesIdoso();
            return;
        }

        idosoSelecionadoTituloLabel.setText(idoso.getNome());
        idosoResumoLabel.setText(idoso.getQuarto() != null
                ? "Morador atualmente acomodado no quarto " + idoso.getQuarto().getNumero() + "."
                : "Idoso sem quarto vinculado no momento.");
        String cpfFormatado = idoso.getCpf() != null ? FormMaskUtil.formatCpf(idoso.getCpf()) : "";
        idosoCpfLabel.setText(cpfFormatado == null || cpfFormatado.isBlank() ? "Nao informado" : cpfFormatado);
        idosoNascimentoLabel.setText(idoso.getDataNascimento() != null
                ? DATA_FORMATTER.format(idoso.getDataNascimento())
                : "Nao informado");
        idosoQuartoLabel.setText(idoso.getQuarto() != null ? "Quarto " + idoso.getQuarto().getNumero() : "Sem quarto");
        idosoObservacoesArea.setText(idoso.getObservacoesGerais() != null && !idoso.getObservacoesGerais().isBlank()
                ? idoso.getObservacoesGerais()
                : "Nenhuma observacao registrada.");
        btnAbrirAtividadesIdoso.setDisable(false);
    }

    private void limparDetalhesIdoso() {
        idosoSelecionadoTituloLabel.setText("Selecione um idoso");
        idosoResumoLabel.setText("Clique em um morador para ver melhor as informacoes e seguir para as atividades.");
        idosoCpfLabel.setText("--");
        idosoNascimentoLabel.setText("--");
        idosoQuartoLabel.setText("--");
        idosoObservacoesArea.setText("Nenhuma observacao registrada.");
        btnAbrirAtividadesIdoso.setDisable(true);
    }

    private <T> TableCell<Quarto, T> criarCelulaTextoCentralizada() {
        return new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(String.valueOf(item));
                }
                setAlignment(Pos.CENTER);
                setStyle("-fx-text-fill: #1d4ed8; -fx-font-weight: 600; -fx-background-color: transparent;");
            }
        };
    }

    private ListCell<Idoso> criarCelulaMorador() {
        return new ListCell<>() {
            private final Label nomeLabel = new Label();
            private final Label metaLabel = new Label();
            private final VBox container = new VBox(4);

            {
                nomeLabel.setWrapText(true);
                nomeLabel.setStyle("-fx-text-fill: #1d4ed8; -fx-font-weight: 800; -fx-font-size: 14px;");
                nomeLabel.setMaxWidth(Double.MAX_VALUE);

                metaLabel.setWrapText(true);
                metaLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px; -fx-font-weight: 600;");
                metaLabel.setMaxWidth(Double.MAX_VALUE);

                container.getChildren().addAll(nomeLabel, metaLabel);
                container.setFillWidth(true);
                container.setAlignment(Pos.CENTER_LEFT);

                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Idoso idoso, boolean empty) {
                super.updateItem(idoso, empty);
                if (empty || idoso == null) {
                    setGraphic(null);
                    setText(null);
                    setStyle("");
                    return;
                }

                nomeLabel.setText(valorOuPadrao(idoso.getNome(), "Morador sem nome"));
                metaLabel.setText("CPF: " + formatarCpfResumido(idoso) + "   |   Nascimento: " + formatarNascimentoResumido(idoso));
                setGraphic(container);
                setStyle("-fx-background-color: transparent; -fx-padding: 10 12;");
            }

            {
                setOnMouseClicked(event -> {
                    if (!isEmpty() && event.getClickCount() == 2) {
                        idososQuartoList.getSelectionModel().select(getItem());
                        atualizarDetalhesIdoso(getItem());
                        handleAbrirAtividadesIdoso();
                    }
                });
            }
        };
    }

    private String formatarCpfResumido(Idoso idoso) {
        if (idoso == null || idoso.getCpf() == null || idoso.getCpf().isBlank()) {
            return "Nao informado";
        }
        return FormMaskUtil.formatCpf(idoso.getCpf());
    }

    private String formatarNascimentoResumido(Idoso idoso) {
        if (idoso == null || idoso.getDataNascimento() == null) {
            return "Nao informado";
        }
        return DATA_FORMATTER.format(idoso.getDataNascimento());
    }

    private String valorOuPadrao(String valor, String padrao) {
        return valor != null && !valor.isBlank() ? valor : padrao;
    }

    @FXML
    private void handleNovoQuarto() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem cadastrar quartos.");
            return;
        }
        modoEdicao = false;
        quartoEmEdicao = null;
        limparFormulario();
        formTitulo.setText("Novo Quarto");
        exibirFormulario();
    }

    @FXML
    private void handleEditarQuarto() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem editar quartos.");
            return;
        }
        Quarto selecionado = quartosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um quarto para editar.");
            return;
        }
        modoEdicao = true;
        quartoEmEdicao = selecionado;
        preencherFormulario(selecionado);
        formTitulo.setText("Editar Quarto " + selecionado.getNumero());
        exibirFormulario();
    }

    @FXML
    private void handleSalvarQuarto() {
        try {
            String numero = numeroField.getText().trim();
            String capacidadeStr = capacidadeField.getText().trim();
            Quarto quartoSalvo;

            if (numero.isEmpty()) {
                AlertUtil.showWarning("Validacao", "O numero do quarto e obrigatorio.");
                return;
            }
            if (capacidadeStr.isEmpty()) {
                AlertUtil.showWarning("Validacao", "A capacidade maxima e obrigatoria.");
                return;
            }

            int capacidade;
            try {
                capacidade = Integer.parseInt(capacidadeStr);
            } catch (NumberFormatException e) {
                AlertUtil.showWarning("Validacao", "A capacidade deve ser um numero inteiro valido.");
                return;
            }
            if (capacidade < 1) {
                AlertUtil.showWarning("Validacao", "A capacidade minima deve ser 1.");
                return;
            }

            if (modoEdicao && quartoEmEdicao != null) {
                quartoEmEdicao.setNumero(numero);
                quartoEmEdicao.setCapacidadeMaxima(capacidade);
                quartoService.editarQuarto(quartoEmEdicao);
                quartoSalvo = quartoService.buscarPorId(quartoEmEdicao.getId());
                AlertUtil.showInfo("Sucesso", "Quarto atualizado com sucesso.");
            } else {
                Quarto novoQuarto = new Quarto();
                novoQuarto.setNumero(numero);
                novoQuarto.setCapacidadeMaxima(capacidade);
                novoQuarto.setAtivo(true);
                quartoService.cadastrarQuarto(novoQuarto);
                quartoSalvo = quartoService.buscarPorNumero(numero);
                AlertUtil.showInfo("Sucesso", "Quarto cadastrado com sucesso.");
            }

            ocultarFormulario();
            limparFormulario();
            carregarQuartos();
            selecionarQuarto(quartoSalvo);
        } catch (IllegalStateException e) {
            AlertUtil.showWarning("Acesso Negado", e.getMessage());
        } catch (IllegalArgumentException e) {
            AlertUtil.showWarning("Validacao", e.getMessage());
        } catch (Exception e) {
            logger.error("Erro ao salvar quarto: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Erro ao salvar quarto: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancelar() {
        ocultarFormulario();
        limparFormulario();
    }

    @FXML
    private void handleAtivarDesativar() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem ativar/desativar quartos.");
            return;
        }
        Quarto selecionado = quartosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um quarto para ativar/desativar.");
            return;
        }
        String acao = selecionado.isAtivo() ? "desativar" : "ativar";
        if (AlertUtil.showConfirmation("Confirmar", "Deseja " + acao + " o quarto " + selecionado.getNumero() + "?")) {
            try {
                quartoService.ativarDesativarQuarto(selecionado.getId());
                carregarQuartos();
                AlertUtil.showInfo("Sucesso", "Quarto " + selecionado.getNumero() + " " + acao + "do com sucesso.");
            } catch (IllegalStateException e) {
                AlertUtil.showWarning("Acesso Negado", e.getMessage());
            } catch (Exception e) {
                logger.error("Erro ao ativar/desativar quarto: {}", e.getMessage(), e);
                AlertUtil.showError("Erro", "Erro ao ativar/desativar quarto: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleExcluirQuarto() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas administradores podem excluir quartos.");
            return;
        }
        Quarto selecionado = quartosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um quarto para excluir.");
            return;
        }
        if (AlertUtil.showConfirmation("Confirmar Exclusao", "Deseja realmente excluir o quarto " + selecionado.getNumero() + "?")) {
            try {
                quartoService.excluirQuarto(selecionado.getId());
                carregarQuartos();
                AlertUtil.showInfo("Sucesso", "Quarto excluido com sucesso.");
            } catch (IllegalStateException e) {
                AlertUtil.showWarning("Erro", e.getMessage());
            } catch (Exception e) {
                logger.error("Erro ao excluir quarto: {}", e.getMessage(), e);
                AlertUtil.showError("Erro", "Erro ao excluir quarto: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleVerDetalhesIdoso() {
        Idoso selecionado = idososQuartoList.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso para ver os detalhes.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/br/com/vetus/view/idoso-detalhes.fxml"));
            DialogPane dialogPane = loader.load();
            IdosoDetalhesController controller = loader.getController();
            controller.configurar(idosoService.buscarPorId(selecionado.getId()));

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Detalhes do Idoso");
            dialog.setDialogPane(dialogPane);
            AlertUtil.applyDialogIcon(dialog);

            ButtonType atividadesButton = new ButtonType("Abrir Atividades", ButtonBar.ButtonData.LEFT);
            dialogPane.getButtonTypes().setAll(atividadesButton, new ButtonType("Fechar", ButtonBar.ButtonData.OK_DONE));
            dialogPane.setPrefWidth(640);
            dialogPane.setMinHeight(Region.USE_PREF_SIZE);

            dialog.showAndWait().ifPresent(buttonType -> {
                if (buttonType == atividadesButton) {
                    abrirAtividadesDoIdoso(selecionado);
                }
            });
        } catch (IOException e) {
            logger.error("Erro ao abrir detalhes do idoso: {}", e.getMessage(), e);
            AlertUtil.showError("Erro", "Nao foi possivel abrir os detalhes do idoso.");
        }
    }

    @FXML
    private void handleAbrirAtividadesIdoso() {
        Idoso selecionado = idososQuartoList.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso para abrir as atividades.");
            return;
        }
        abrirAtividadesDoIdoso(selecionado);
    }

    @FXML
    private void handleVincularIdoso() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas podem vincular idosos a quartos.");
            return;
        }
        Quarto selecionado = quartosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um quarto para vincular um idoso.");
            return;
        }
        if (!selecionado.isAtivo()) {
            AlertUtil.showWarning("Aviso", "Nao e possivel vincular idosos a um quarto inativo.");
            return;
        }

        List<Idoso> idososSemQuarto = idosoService.listarSemQuarto();
        if (idososSemQuarto.isEmpty()) {
            AlertUtil.showInfo("Informacao", "Nao ha idosos sem quarto disponiveis para vincular.");
            return;
        }

        ChoiceDialog<Idoso> dialog = new ChoiceDialog<>(idososSemQuarto.get(0), idososSemQuarto);
        dialog.setTitle("Vincular Idoso ao Quarto " + selecionado.getNumero());
        dialog.setHeaderText("Selecione o idoso para vincular ao quarto " + selecionado.getNumero());
        dialog.setContentText("Idoso:");
        AlertUtil.applyDialogIcon(dialog);
        dialog.getDialogPane().setPrefWidth(400);

        Optional<Idoso> resultado = dialog.showAndWait();
        resultado.ifPresent(idoso -> {
            try {
                boolean sucesso = idosoService.vincularAoQuarto(idoso.getId(), selecionado.getId());
                if (sucesso) {
                    carregarQuartos();
                    selecionarQuarto(selecionado);
                    AlertUtil.showInfo("Sucesso", "Idoso " + idoso.getNome() + " vinculado ao quarto " + selecionado.getNumero() + ".");
                } else {
                    AlertUtil.showWarning("Erro", "Nao foi possivel vincular. O quarto pode estar cheio.");
                }
            } catch (IllegalStateException e) {
                AlertUtil.showWarning("Acesso Negado", e.getMessage());
            } catch (Exception e) {
                logger.error("Erro ao vincular idoso: {}", e.getMessage(), e);
                AlertUtil.showError("Erro", "Erro ao vincular idoso: " + e.getMessage());
            }
        });
    }

    @FXML
    private void handleTransferirIdoso() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas podem transferir idosos entre quartos.");
            return;
        }
        Idoso idosoSelecionado = idososQuartoList.getSelectionModel().getSelectedItem();
        if (idosoSelecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso na lista para transferir.");
            return;
        }

        List<Quarto> quartosDisponiveis = quartoService.listarAtivosComCapacidade();
        if (idosoSelecionado.getQuarto() != null) {
            quartosDisponiveis.removeIf(q -> q.getId().equals(idosoSelecionado.getQuarto().getId()));
        }

        if (quartosDisponiveis.isEmpty()) {
            AlertUtil.showInfo("Informacao", "Nao ha quartos disponiveis com capacidade para transferencia.");
            return;
        }

        ChoiceDialog<Quarto> dialog = new ChoiceDialog<>(quartosDisponiveis.get(0), quartosDisponiveis);
        dialog.setTitle("Transferir Idoso");
        dialog.setHeaderText("Transferir " + idosoSelecionado.getNome() + " para outro quarto");
        dialog.setContentText("Quarto destino:");
        AlertUtil.applyDialogIcon(dialog);
        dialog.getDialogPane().setPrefWidth(400);

        Quarto quartoOrigem = quartosTable.getSelectionModel().getSelectedItem();
        Long quartoOrigemId = quartoOrigem != null ? quartoOrigem.getId() : null;

        Optional<Quarto> resultado = dialog.showAndWait();
        resultado.ifPresent(quartoDestino -> {
            try {
                boolean sucesso = idosoService.transferirQuarto(idosoSelecionado.getId(), quartoDestino.getId());
                if (sucesso) {
                    carregarQuartos();
                    if (quartoOrigemId != null) {
                        selecionarQuarto(quartoService.buscarPorId(quartoOrigemId));
                    }
                    AlertUtil.showInfo("Sucesso", "Idoso " + idosoSelecionado.getNome()
                            + " transferido para o quarto " + quartoDestino.getNumero() + ".");
                } else {
                    AlertUtil.showWarning("Erro", "Nao foi possivel transferir. O quarto destino pode estar cheio.");
                }
            } catch (IllegalStateException e) {
                AlertUtil.showWarning("Acesso Negado", e.getMessage());
            } catch (Exception e) {
                logger.error("Erro ao transferir idoso: {}", e.getMessage(), e);
                AlertUtil.showError("Erro", "Erro ao transferir idoso: " + e.getMessage());
            }
        });
    }

    @FXML
    private void handleDesvincularIdoso() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            AlertUtil.showWarning("Acesso Negado", "Apenas recepcionistas podem desvincular idosos de quartos.");
            return;
        }
        Idoso idosoSelecionado = idososQuartoList.getSelectionModel().getSelectedItem();
        if (idosoSelecionado == null) {
            AlertUtil.showWarning("Aviso", "Selecione um idoso na lista para desvincular.");
            return;
        }
        Quarto quartoAtual = quartosTable.getSelectionModel().getSelectedItem();
        Long quartoAtualId = quartoAtual != null ? quartoAtual.getId() : null;

        if (AlertUtil.showConfirmation("Confirmar", "Deseja desvincular " + idosoSelecionado.getNome() + " deste quarto?")) {
            try {
                idosoService.desvincularDoQuarto(idosoSelecionado.getId());
                carregarQuartos();
                if (quartoAtualId != null) {
                    selecionarQuarto(quartoService.buscarPorId(quartoAtualId));
                }
                AlertUtil.showInfo("Sucesso", "Idoso " + idosoSelecionado.getNome() + " desvinculado do quarto.");
            } catch (IllegalStateException e) {
                AlertUtil.showWarning("Acesso Negado", e.getMessage());
            } catch (Exception e) {
                logger.error("Erro ao desvincular idoso: {}", e.getMessage(), e);
                AlertUtil.showError("Erro", "Erro ao desvincular idoso: " + e.getMessage());
            }
        }
    }

    private void abrirAtividadesDoIdoso(Idoso idoso) {
        if (idoso == null || idoso.getId() == null) {
            AlertUtil.showWarning("Aviso", "Nao foi possivel identificar o idoso selecionado.");
            return;
        }

        AtividadeNavegacaoContext.definirIdosoSelecionadoId(idoso.getId());
        boolean abriu = DashboardController.abrirModulo("Atividades", "atividades");
        if (!abriu) {
            AlertUtil.showWarning("Navegacao", "Nao foi possivel abrir a tela de atividades agora.");
        }
    }

    private void selecionarQuarto(Quarto quarto) {
        if (quarto == null || quarto.getId() == null) {
            return;
        }
        for (Quarto item : quartosTable.getItems()) {
            if (quarto.getId().equals(item.getId())) {
                quartosTable.getSelectionModel().select(item);
                quartosTable.scrollTo(item);
                quartosTable.refresh();
                return;
            }
        }
    }

    private void preencherFormulario(Quarto quarto) {
        numeroField.setText(quarto.getNumero());
        capacidadeField.setText(String.valueOf(quarto.getCapacidadeMaxima()));
    }

    private void limparFormulario() {
        numeroField.setText("");
        capacidadeField.setText("");
    }

    private void exibirFormulario() {
        formContainer.setVisible(true);
        formContainer.setManaged(true);
    }

    private void ocultarFormulario() {
        formContainer.setVisible(false);
        formContainer.setManaged(false);
    }
}
