package br.com.vetus.service;

import br.com.vetus.model.Atividade;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
import br.com.vetus.model.Usuario;
import br.com.vetus.service.report.PdfMetric;
import br.com.vetus.service.report.PdfReportDocument;
import br.com.vetus.service.report.PdfReportExporter;
import br.com.vetus.service.report.PdfSection;
import br.com.vetus.service.report.PdfSignatory;
import br.com.vetus.util.FormMaskUtil;
import br.com.vetus.util.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RelatorioService {
    private static final Logger logger = LoggerFactory.getLogger(RelatorioService.class);
    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATA_HORA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String INSTITUICAO_NOME = "Vetus";
    private static final String INSTITUICAO_UNIDADE = "Gestao de ILPI e acompanhamento assistencial";

    private final QuartoService quartoService;
    private final IdosoService idosoService;
    private final MedicamentoService medicamentoService;
    private final AtividadeService atividadeService;
    private final OcorrenciaService ocorrenciaService;
    private final AuditoriaService auditoriaService;
    private final PdfReportExporter pdfReportExporter;

    public RelatorioService() {
        this(new QuartoService(), new IdosoService(), new MedicamentoService(), new AtividadeService(), new OcorrenciaService(), new AuditoriaService());
    }

    public RelatorioService(QuartoService quartoService, IdosoService idosoService, MedicamentoService medicamentoService) {
        this(quartoService, idosoService, medicamentoService, new AtividadeService(), new OcorrenciaService(), new AuditoriaService());
    }

    public RelatorioService(QuartoService quartoService, IdosoService idosoService, MedicamentoService medicamentoService,
                            AtividadeService atividadeService, OcorrenciaService ocorrenciaService) {
        this(quartoService, idosoService, medicamentoService, atividadeService, ocorrenciaService, new AuditoriaService());
    }

    public RelatorioService(QuartoService quartoService, IdosoService idosoService, MedicamentoService medicamentoService,
                            AtividadeService atividadeService, OcorrenciaService ocorrenciaService, AuditoriaService auditoriaService) {
        this.quartoService = quartoService;
        this.idosoService = idosoService;
        this.medicamentoService = medicamentoService;
        this.atividadeService = atividadeService;
        this.ocorrenciaService = ocorrenciaService;
        this.auditoriaService = auditoriaService;
        this.pdfReportExporter = new PdfReportExporter();
    }

    public String gerarRelatorioMedicamentos() {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        List<Medicamento> medicamentos = medicamentoService.listarTodos();
        PdfReportDocument documento = criarDocumentoMedicamentos(medicamentos);
        logger.info("Relatorio de medicamentos gerado com {} itens", medicamentos.size());
        return renderizarTexto(documento);
    }

    public Path exportarRelatorioMedicamentos(Path destino) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        List<Medicamento> medicamentos = medicamentoService.listarTodos();
        Path arquivo = exportarPdf(destino, criarDocumentoMedicamentos(medicamentos));
        registrarAuditoria("Exportou relatorio de medicamentos em PDF: " + arquivo.toAbsolutePath());
        return arquivo;
    }

    public String gerarRelatorioGeralInstituicao() {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        List<Quarto> quartos = quartoService.listarTodos();
        List<Idoso> idosos = idosoService.listarTodos();
        PdfReportDocument documento = criarDocumentoGeral(quartos, idosos);
        logger.info("Relatorio geral da instituicao gerado");
        return renderizarTexto(documento);
    }

    public Path exportarRelatorioGeralInstituicao(Path destino) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        List<Quarto> quartos = quartoService.listarTodos();
        List<Idoso> idosos = idosoService.listarTodos();
        Path arquivo = exportarPdf(destino, criarDocumentoGeral(quartos, idosos));
        registrarAuditoria("Exportou relatorio geral da instituicao em PDF: " + arquivo.toAbsolutePath());
        return arquivo;
    }

    public String exportarAgendaDiariaIdoso(Long idosoId) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR, PerfilUsuario.ENFERMEIRO);
        AgendaRelatorioDados agenda = carregarAgenda(idosoId);
        if (agenda == null) {
            return "Idoso nao encontrado.";
        }

        logger.info("Agenda diaria gerada para idoso: {}", agenda.idoso().getNome());
        return renderizarTexto(criarDocumentoAgenda(agenda));
    }

    public Path exportarAgendaDiariaIdoso(Long idosoId, Path destino) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR, PerfilUsuario.ENFERMEIRO);
        AgendaRelatorioDados agenda = carregarAgenda(idosoId);
        if (agenda == null) {
            throw new IllegalArgumentException("Idoso nao encontrado.");
        }

        Path arquivo = exportarPdf(destino, criarDocumentoAgenda(agenda));
        registrarAuditoria("Exportou agenda diaria do idoso ID " + idosoId + " em PDF: " + arquivo.toAbsolutePath());
        return arquivo;
    }

    private AgendaRelatorioDados carregarAgenda(Long idosoId) {
        Idoso idoso = idosoService.buscarPorId(idosoId);
        if (idoso == null) {
            return null;
        }

        LocalDate hoje = LocalDate.now();
        List<Medicamento> medicamentos = medicamentoService.listarPorIdoso(idosoId).stream()
                .sorted(Comparator.comparing(Medicamento::getHorarioPrescrito, Comparator.nullsLast(LocalTime::compareTo))
                        .thenComparing(Medicamento::getNome, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        List<Atividade> atividades = atividadeService.listarPorData(hoje).stream()
                .filter(atividade -> pertenceAoIdoso(atividade.getIdoso(), idosoId))
                .sorted(Comparator.comparing(Atividade::getHorario, Comparator.nullsLast(LocalTime::compareTo)))
                .toList();
        List<Ocorrencia> ocorrencias = ocorrenciaService.listarPorData(hoje).stream()
                .filter(ocorrencia -> pertenceAoIdoso(ocorrencia.getIdoso(), idosoId))
                .sorted(Comparator.comparing(Ocorrencia::getData, Comparator.nullsLast(LocalDateTime::compareTo)))
                .toList();

        return new AgendaRelatorioDados(idoso, hoje, medicamentos, atividades, ocorrencias);
    }

    private PdfReportDocument criarDocumentoMedicamentos(List<Medicamento> medicamentos) {
        List<Medicamento> ordenados = medicamentos.stream()
                .sorted(Comparator.comparing((Medicamento medicamento) -> nomeIdoso(medicamento.getIdoso()), String::compareToIgnoreCase)
                        .thenComparing(Medicamento::getHorarioPrescrito, Comparator.nullsLast(LocalTime::compareTo))
                        .thenComparing(Medicamento::getNome, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();

        int totalIdosos = (int) ordenados.stream()
                .map(Medicamento::getIdoso)
                .filter(idoso -> idoso != null && idoso.getId() != null)
                .map(Idoso::getId)
                .distinct()
                .count();
        int totalComObservacao = (int) ordenados.stream()
                .map(Medicamento::getObservacoes)
                .filter(obs -> obs != null && !obs.isBlank())
                .count();

        Map<String, List<Medicamento>> porIdoso = ordenados.stream()
                .collect(Collectors.groupingBy(medicamento -> nomeIdoso(medicamento.getIdoso()), LinkedHashMap::new, Collectors.toList()));

        List<PdfSection> secoes;
        if (ordenados.isEmpty()) {
            secoes = List.of(new PdfSection("Medicamentos cadastrados", List.of("Nenhum medicamento cadastrado.")));
        } else {
            secoes = porIdoso.entrySet().stream()
                    .map(entry -> new PdfSection(
                            "Idoso: " + entry.getKey(),
                            entry.getValue().stream().map(this::formatarMedicamentoCompleto).toList()))
                    .toList();
        }

        return new PdfReportDocument(
                INSTITUICAO_NOME,
                INSTITUICAO_UNIDADE,
                "RELATORIO DE MEDICAMENTOS",
                "Consolidado da medicacao cadastrada na instituicao.",
                gerarCodigoDocumento("MED"),
                "Uso administrativo interno",
                agoraFormatado(),
                nomeUsuarioLogado(),
                perfilUsuarioLogado(),
                List.of(
                        new PdfMetric("Total de medicamentos", String.valueOf(ordenados.size())),
                        new PdfMetric("Idosos atendidos", String.valueOf(totalIdosos)),
                        new PdfMetric("Com observacao", String.valueOf(totalComObservacao))
                ),
                secoes,
                List.of(
                        new PdfSignatory("Emitido por", nomeUsuarioLogado(), perfilUsuarioLogado()),
                        new PdfSignatory("Validacao administrativa", "Coordenacao da instituicao", "Assinatura manual ou digital")
                )
        );
    }

    private PdfReportDocument criarDocumentoGeral(List<Quarto> quartos, List<Idoso> idosos) {
        List<Quarto> quartosOrdenados = quartos.stream()
                .sorted(Comparator.comparing(Quarto::getNumero, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        List<Idoso> idososOrdenados = idosos.stream()
                .sorted(Comparator.comparing(Idoso::getNome, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();

        int quartosAtivos = (int) quartosOrdenados.stream().filter(Quarto::isAtivo).count();
        int idososSemQuarto = (int) idososOrdenados.stream().filter(idoso -> idoso.getQuarto() == null).count();

        List<String> linhasQuartos = quartosOrdenados.isEmpty()
                ? List.of("Nenhum quarto cadastrado.")
                : quartosOrdenados.stream().flatMap(quarto -> formatarLinhasQuarto(quarto).stream()).toList();
        List<String> linhasIdosos = idososOrdenados.isEmpty()
                ? List.of("Nenhum idoso cadastrado.")
                : idososOrdenados.stream()
                        .map(idoso -> "- " + nomeIdoso(idoso)
                                + " | Quarto: " + (idoso.getQuarto() != null ? valorOuTraco(idoso.getQuarto().getNumero()) : "Sem quarto"))
                        .toList();

        return new PdfReportDocument(
                INSTITUICAO_NOME,
                INSTITUICAO_UNIDADE,
                "RELATORIO GERAL DA INSTITUICAO",
                "Visao consolidada de quartos, ocupacao e moradores.",
                gerarCodigoDocumento("GER"),
                "Uso gerencial e auditoria interna",
                agoraFormatado(),
                nomeUsuarioLogado(),
                perfilUsuarioLogado(),
                List.of(
                        new PdfMetric("Total de quartos", String.valueOf(quartosOrdenados.size())),
                        new PdfMetric("Total de idosos", String.valueOf(idososOrdenados.size())),
                        new PdfMetric("Quartos ativos", String.valueOf(quartosAtivos))
                ),
                List.of(
                        new PdfSection("Quartos", linhasQuartos),
                        new PdfSection("Idosos cadastrados", linhasIdosos),
                        new PdfSection("Indicadores", List.of("Idosos sem quarto vinculado: " + idososSemQuarto))
                ),
                List.of(
                        new PdfSignatory("Emitido por", nomeUsuarioLogado(), perfilUsuarioLogado()),
                        new PdfSignatory("Validacao institucional", "Direcao administrativa", "Assinatura manual ou digital")
                )
        );
    }

    private PdfReportDocument criarDocumentoAgenda(AgendaRelatorioDados agenda) {
        List<String> medicamentos = agenda.medicamentos().isEmpty()
                ? List.of("Nenhum medicamento cadastrado.")
                : agenda.medicamentos().stream().map(this::formatarMedicamentoAgenda).toList();
        List<String> atividades = agenda.atividades().isEmpty()
                ? List.of("Nenhuma atividade programada para hoje.")
                : agenda.atividades().stream().map(this::formatarAtividade).toList();
        List<String> ocorrencias = agenda.ocorrencias().isEmpty()
                ? List.of("Nenhuma ocorrencia registrada hoje.")
                : agenda.ocorrencias().stream().map(this::formatarOcorrencia).toList();

        return new PdfReportDocument(
                INSTITUICAO_NOME,
                INSTITUICAO_UNIDADE,
                "AGENDA DIARIA DO IDOSO",
                "Rotina diaria de " + nomeIdoso(agenda.idoso()) + ".",
                gerarCodigoDocumento("AGD"),
                "Uso assistencial interno",
                agoraFormatado(),
                nomeUsuarioLogado(),
                perfilUsuarioLogado(),
                List.of(
                        new PdfMetric("Medicamentos", String.valueOf(agenda.medicamentos().size())),
                        new PdfMetric("Atividades", String.valueOf(agenda.atividades().size())),
                        new PdfMetric("Ocorrencias", String.valueOf(agenda.ocorrencias().size()))
                ),
                List.of(
                        new PdfSection("Identificacao", List.of("Idoso: " + nomeIdoso(agenda.idoso()))),
                        new PdfSection("Medicamentos", medicamentos),
                        new PdfSection("Atividades", atividades),
                        new PdfSection("Ocorrencias do dia", ocorrencias)
                ),
                List.of(
                        new PdfSignatory("Emitido por", nomeUsuarioLogado(), perfilUsuarioLogado()),
                        new PdfSignatory("Responsavel pelo plantao", "Enfermagem / equipe assistencial", "Assinatura manual ou digital")
                )
        );
    }

    private List<String> formatarLinhasQuarto(Quarto quarto) {
        List<Idoso> idososDoQuarto = quarto.getId() != null
                ? quartoService.listarIdososPorQuarto(quarto.getId()).stream()
                        .sorted(Comparator.comparing(Idoso::getNome, Comparator.nullsLast(String::compareToIgnoreCase)))
                        .toList()
                : List.of();

        List<String> linhas = new ArrayList<>();
        linhas.add("Quarto " + valorOuTraco(quarto.getNumero())
                + " | Capacidade: " + quarto.getCapacidadeMaxima()
                + " | Idosos vinculados: " + idososDoQuarto.size()
                + " | Status: " + (quarto.isAtivo() ? "Ativo" : "Inativo"));

        if (idososDoQuarto.isEmpty()) {
            linhas.add("  - Nenhum idoso vinculado.");
        } else {
            idososDoQuarto.forEach(idoso -> linhas.add("  - " + nomeIdoso(idoso)
                    + " | CPF: " + valorOuTraco(FormMaskUtil.formatCpf(idoso.getCpf()))));
        }
        return linhas;
    }

    private String formatarMedicamentoCompleto(Medicamento medicamento) {
        return "- Medicamento: " + valorOuTraco(medicamento.getNome())
                + " | Dosagem: " + valorOuTraco(medicamento.getDosagem())
                + " | Horario: " + formatarHorario(medicamento.getHorarioPrescrito())
                + " | Observacoes: " + valorOuTraco(medicamento.getObservacoes());
    }

    private String formatarMedicamentoAgenda(Medicamento medicamento) {
        return formatarHorario(medicamento.getHorarioPrescrito())
                + " - " + valorOuTraco(medicamento.getNome())
                + " (" + valorOuTraco(medicamento.getDosagem()) + ")"
                + " | Obs: " + valorOuTraco(medicamento.getObservacoes());
    }

    private String formatarAtividade(Atividade atividade) {
        return formatarHorario(atividade.getHorario())
                + " - " + valorOuTraco(atividade.getDescricao())
                + " | Status: " + (atividade.isRealizada() ? "Realizada" : "Pendente")
                + " | Responsavel: " + (atividade.getResponsavel() != null ? valorOuTraco(atividade.getResponsavel().getNome()) : "--");
    }

    private String formatarOcorrencia(Ocorrencia ocorrencia) {
        return formatarHorario(ocorrencia.getData() != null ? ocorrencia.getData().toLocalTime() : null)
                + " - " + valorOuTraco(ocorrencia.getDescricao())
                + " | Responsavel: " + (ocorrencia.getResponsavel() != null ? valorOuTraco(ocorrencia.getResponsavel().getNome()) : "--");
    }

    private String renderizarTexto(PdfReportDocument documento) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(documento.title()).append(" ===\n");
        if (!documento.subtitle().isBlank()) {
            sb.append(documento.subtitle()).append("\n");
        }
        sb.append("Instituicao: ").append(documento.institutionName()).append("\n");
        sb.append("Codigo: ").append(documento.documentCode()).append("\n");
        sb.append("Classificacao: ").append(documento.classification()).append("\n");
        sb.append("Emitido por: ").append(documento.issuedBy()).append(" - ").append(documento.issuedRole()).append("\n");
        sb.append("Gerado em: ").append(documento.generatedAt()).append("\n\n");

        if (!documento.metrics().isEmpty()) {
            sb.append("--- RESUMO ---\n");
            documento.metrics().forEach(metric -> sb.append(metric.label()).append(": ").append(metric.value()).append("\n"));
            sb.append("\n");
        }

        for (PdfSection secao : documento.sections()) {
            sb.append("--- ").append(secao.title()).append(" ---\n");
            if (secao.lines().isEmpty()) {
                sb.append("Sem registros para exibir.\n");
            } else {
                secao.lines().forEach(line -> sb.append(line).append("\n"));
            }
            sb.append("\n");
        }
        return sb.toString().trim();
    }

    private Path exportarPdf(Path destino, PdfReportDocument documento) {
        Path arquivo = pdfReportExporter.export(destino, documento);
        logger.info("Relatorio exportado para {}", arquivo.toAbsolutePath());
        return arquivo;
    }

    private boolean pertenceAoIdoso(Idoso idoso, Long idosoId) {
        return idoso != null && idoso.getId() != null && idoso.getId().equals(idosoId);
    }

    private String nomeIdoso(Idoso idoso) {
        return idoso != null ? valorOuTraco(idoso.getNome()) : "Sem idoso";
    }

    private String valorOuTraco(String valor) {
        return valor != null && !valor.isBlank() ? valor : "--";
    }

    private String formatarHorario(LocalTime horario) {
        return horario != null ? horario.format(HORA_FORMATTER) : "--:--";
    }

    private String agoraFormatado() {
        return LocalDateTime.now().format(DATA_HORA_FORMATTER);
    }

    private String gerarCodigoDocumento(String prefixo) {
        return "VETUS-" + prefixo + "-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
    }

    private String nomeUsuarioLogado() {
        Usuario usuario = SessionManager.getUsuarioLogado();
        return usuario != null ? valorOuTraco(usuario.getNome()) : "Sistema Vetus";
    }

    private String perfilUsuarioLogado() {
        Usuario usuario = SessionManager.getUsuarioLogado();
        if (usuario == null || usuario.getPerfil() == null) {
            return "Emissao automatizada";
        }
        return formatarPerfil(usuario.getPerfil());
    }

    private String formatarPerfil(PerfilUsuario perfil) {
        String nome = perfil.name().toLowerCase().replace('_', ' ');
        String[] partes = nome.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String parte : partes) {
            if (parte.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(parte.charAt(0)));
            if (parte.length() > 1) {
                sb.append(parte.substring(1));
            }
        }
        return sb.toString();
    }

    private void validarPermissao(PerfilUsuario... perfisPermitidos) {
        if (!SessionManager.temPerfil(perfisPermitidos)) {
            throw new IllegalStateException("Voce nao tem permissao para exportar este relatorio.");
        }
    }

    private void registrarAuditoria(String acao) {
        try {
            Usuario usuarioLogado = SessionManager.getUsuarioLogado();
            if (usuarioLogado != null) {
                auditoriaService.registrarAcao(usuarioLogado, acao);
            }
        } catch (Exception e) {
            logger.warn("Erro ao registrar auditoria: {}", e.getMessage());
        }
    }

    private record AgendaRelatorioDados(
            Idoso idoso,
            LocalDate data,
            List<Medicamento> medicamentos,
            List<Atividade> atividades,
            List<Ocorrencia> ocorrencias
    ) {
    }
}
