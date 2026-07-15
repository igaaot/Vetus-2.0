package br.com.vetus.service;

import br.com.vetus.dao.MedicamentoDAO;
import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.StatusMedicamento;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class MedicamentoService {
    private static final Logger logger = LoggerFactory.getLogger(MedicamentoService.class);
    private static final long MINUTOS_PARA_ATRASO = 30;
    private static final long MINUTOS_ANTES_DA_JANELA = 60;
    private static final long MINUTOS_DEPOIS_DA_JANELA = 30;
    private static final DateTimeFormatter HORARIO_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final MedicamentoDAO medicamentoDAO;
    private final Supplier<LocalDateTime> agoraSupplier;
    private final AuditoriaService auditoriaService;

    public MedicamentoService() {
        this(new MedicamentoDAO(), LocalDateTime::now, new AuditoriaService());
    }

    public MedicamentoService(MedicamentoDAO medicamentoDAO) {
        this(medicamentoDAO, LocalDateTime::now, new AuditoriaService());
    }

    public MedicamentoService(MedicamentoDAO medicamentoDAO, Supplier<LocalDateTime> agoraSupplier) {
        this(medicamentoDAO, agoraSupplier, new AuditoriaService());
    }

    public MedicamentoService(MedicamentoDAO medicamentoDAO, Supplier<LocalDateTime> agoraSupplier, AuditoriaService auditoriaService) {
        this.medicamentoDAO = medicamentoDAO;
        this.agoraSupplier = agoraSupplier;
        this.auditoriaService = auditoriaService;
    }

    public void cadastrarMedicamento(Medicamento medicamento) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA);
        Medicamento preparado = prepararMedicamento(medicamento, Boolean.TRUE);
        medicamentoDAO.salvar(preparado);
        logger.info("Medicamento cadastrado: {} para {}", preparado.getNome(), preparado.getIdoso().getNome());
        registrarAuditoria("Cadastrou medicamento " + preparado.getNome()
                + " para idoso " + preparado.getIdoso().getNome());
    }

    public void atualizarMedicamento(Medicamento medicamento) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA);
        if (medicamento == null || medicamento.getId() == null) {
            throw new IllegalArgumentException("Selecione o medicamento que sera atualizado.");
        }

        Medicamento existente = medicamentoDAO.buscarPorIdDetalhado(medicamento.getId());
        if (existente == null) {
            throw new IllegalArgumentException("Medicamento nao encontrado para atualizacao.");
        }

        Medicamento preparado = prepararMedicamento(medicamento, !isMedicamentoInativo(existente));
        preparado.setId(existente.getId());
        medicamentoDAO.atualizar(preparado);
        logger.info("Medicamento atualizado: {} para {}", preparado.getNome(), preparado.getIdoso().getNome());
        registrarAuditoria("Atualizou medicamento " + preparado.getNome()
                + " para idoso " + preparado.getIdoso().getNome());
    }

    public void inativarMedicamento(Long medicamentoId) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA);
        if (medicamentoId == null) {
            throw new IllegalArgumentException("Selecione o medicamento que sera inativado.");
        }

        Medicamento existente = medicamentoDAO.buscarPorIdDetalhado(medicamentoId);
        if (existente == null) {
            throw new IllegalArgumentException("Medicamento nao encontrado para inativacao.");
        }
        if (isMedicamentoInativo(existente)) {
            throw new IllegalArgumentException("Esse medicamento ja esta inativo.");
        }

        existente.setAtivo(Boolean.FALSE);
        medicamentoDAO.atualizar(existente);
        logger.info("Medicamento inativado: {} para {}", existente.getNome(), existente.getIdoso().getNome());
        registrarAuditoria("Inativou medicamento " + existente.getNome()
                + " do idoso " + existente.getIdoso().getNome());
    }

    public void ativarDesativarMedicamento(Long medicamentoId) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA);
        if (medicamentoId == null) {
            throw new IllegalArgumentException("Selecione o medicamento que tera o status alterado.");
        }

        Medicamento existente = medicamentoDAO.buscarPorIdDetalhado(medicamentoId);
        if (existente == null) {
            throw new IllegalArgumentException("Medicamento nao encontrado para alteracao de status.");
        }

        boolean ativando = isMedicamentoInativo(existente);
        existente.setAtivo(ativando);
        medicamentoDAO.atualizar(existente);

        String acao = ativando ? "ativado" : "inativado";
        logger.info("Medicamento {}: {} para {}", acao, existente.getNome(), existente.getIdoso().getNome());
        registrarAuditoria((ativando ? "Ativou medicamento " : "Inativou medicamento ")
                + existente.getNome() + " do idoso " + existente.getIdoso().getNome());
    }

    public List<Medicamento> listarTodos() {
        return medicamentoDAO.listarTodos();
    }

    public List<Medicamento> listarPorIdoso(Long idosoId) {
        return medicamentoDAO.listarPorIdoso(idosoId);
    }

    public void registrarAdministracao(AdministracaoMedicamento administracao) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        validarAdministracao(administracao);
        preencherResponsavel(administracao);
        if (administracao.getStatus() == null) {
            administracao.setStatus(StatusMedicamento.PENDENTE);
        }
        medicamentoDAO.salvarAdministracao(administracao);
        logger.info("Administracao de medicamento registrada: {} - Status: {}",
                administracao.getMedicamento().getNome(), administracao.getStatus());
        registrarAuditoria("Registrou administracao de medicamento "
                + administracao.getMedicamento().getNome() + " com status " + administracao.getStatus());
    }

    public void atualizarAdministracao(AdministracaoMedicamento administracao) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        validarAdministracao(administracao);
        aplicarRegrasAtualizacao(administracao);
        medicamentoDAO.atualizarAdministracao(administracao);
        logger.info("Administracao atualizada - Status: {}", administracao.getStatus());
        registrarAuditoria("Atualizou administracao de medicamento "
                + administracao.getMedicamento().getNome() + " para status " + administracao.getStatus());
    }

    public List<AdministracaoMedicamento> listarAdministracoesPorData(LocalDate data) {
        LocalDate dataReferencia = data != null ? data : agoraSupplier.get().toLocalDate();
        if (agoraSupplier.get().toLocalDate().equals(dataReferencia)) {
            garantirAdministracoesDoDia(dataReferencia);
            atualizarAtrasosAutomaticamente(dataReferencia);
        }
        return medicamentoDAO.listarAdministracoesPorData(dataReferencia).stream()
                .filter(administracao -> !isAdministracaoOcultaPorMedicamentoInativo(administracao))
                .toList();
    }

    public List<AdministracaoMedicamento> listarHistoricoAdministracoes() {
        atualizarAtrasosAutomaticamente(agoraSupplier.get().toLocalDate());
        return medicamentoDAO.listarHistoricoAdministracoes().stream()
                .filter(administracao -> !isAdministracaoOcultaPorMedicamentoInativo(administracao))
                .toList();
    }

    public List<AdministracaoMedicamento> listarIntercorrenciasMedicacao() {
        return listarHistoricoAdministracoes().stream()
                .filter(this::isIntercorrenciaMedicacao)
                .toList();
    }

    public boolean verificarAtraso(Medicamento medicamento, LocalTime horarioReal) {
        if (medicamento == null || medicamento.getHorarioPrescrito() == null || horarioReal == null) {
            return false;
        }
        Duration atraso = Duration.between(medicamento.getHorarioPrescrito(), horarioReal);
        return atraso.toMinutes() > MINUTOS_PARA_ATRASO;
    }

    public long contarAtrasados() {
        LocalDate hoje = agoraSupplier.get().toLocalDate();
        garantirAdministracoesDoDia(hoje);
        atualizarAtrasosAutomaticamente(hoje);
        return medicamentoDAO.contarAtrasados();
    }

    public String gerarRelatorioMedicamentos() {
        List<Medicamento> medicamentos = medicamentoDAO.listarTodos();
        StringBuilder sb = new StringBuilder();
        sb.append("=== RELATORIO DE MEDICAMENTOS ===\n\n");
        sb.append("Total de medicamentos cadastrados: ").append(medicamentos.size()).append("\n\n");

        for (Medicamento med : medicamentos) {
            sb.append("- ").append(med.getNome())
              .append(" | Dosagem: ").append(med.getDosagem())
              .append(" | Status: ").append(isMedicamentoInativo(med) ? "Inativo" : "Ativo")
              .append(" | Programacao: ").append(descreverProgramacao(med))
              .append("\n");
        }

        logger.info("Relatorio de medicamentos gerado com {} itens", medicamentos.size());
        return sb.toString();
    }

    public void marcarComoTomado(AdministracaoMedicamento administracao) {
        marcarComoTomado(administracao, null);
    }

    public void marcarComoTomado(AdministracaoMedicamento administracao, String justificativaAtraso) {
        if (administracao == null) {
            throw new IllegalArgumentException("Selecione uma administracao de medicamento.");
        }
        boolean estavaAtrasado = administracao.getStatus() == StatusMedicamento.ATRASADO;
        validarDosePendenteOuAtrasadaParaMarcacao(administracao);
        validarJanelaParaMarcacaoSeNecessario(administracao);
        administracao.setStatus(StatusMedicamento.TOMADO);
        administracao.setMotivoCancelamento(estavaAtrasado
                ? validarJustificativaAdministracao(justificativaAtraso, "Informe o motivo do atraso da dose.")
                : null);
        administracao.setHorarioReal(agoraSupplier.get().toLocalTime().withSecond(0).withNano(0));
        preencherResponsavel(administracao);
        atualizarAdministracao(administracao);
    }

    public void marcarComoRecusado(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            throw new IllegalArgumentException("Selecione uma administracao de medicamento.");
        }
        validarDosePendenteOuAtrasadaParaMarcacao(administracao);
        validarJanelaParaMarcacaoSeNecessario(administracao);
        administracao.setStatus(StatusMedicamento.RECUSADO);
        administracao.setMotivoCancelamento(null);
        administracao.setHorarioReal(agoraSupplier.get().toLocalTime().withSecond(0).withNano(0));
        preencherResponsavel(administracao);
        atualizarAdministracao(administracao);
    }

    public void cancelarDose(AdministracaoMedicamento administracao, String motivo) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        if (administracao == null) {
            throw new IllegalArgumentException("Selecione uma administracao de medicamento.");
        }

        StatusMedicamento statusAtual = administracao.getStatus();
        if (statusAtual == StatusMedicamento.TOMADO || statusAtual == StatusMedicamento.RECUSADO) {
            throw new IllegalArgumentException("Doses ja tomadas ou recusadas nao podem ser canceladas.");
        }
        if (statusAtual == StatusMedicamento.CANCELADO) {
            throw new IllegalArgumentException("Essa dose ja esta cancelada.");
        }

        String motivoNormalizado = validarJustificativaAdministracao(motivo,
                "Informe o motivo do cancelamento da dose.");

        administracao.setStatus(StatusMedicamento.CANCELADO);
        administracao.setMotivoCancelamento(motivoNormalizado);
        administracao.setHorarioReal(null);
        preencherResponsavel(administracao);
        atualizarAdministracao(administracao);
    }

    public String descreverProgramacao(Medicamento medicamento) {
        if (medicamento == null || medicamento.getHorarioPrescrito() == null) {
            return "--:--";
        }
        String horarioBase = (medicamento.getDataInicio() != null
                ? medicamento.getDataInicio() + " "
                : "") + HORARIO_FORMATTER.format(medicamento.getHorarioPrescrito());
        Integer intervaloHoras = medicamento.getIntervaloHoras();
        if (intervaloHoras == null) {
            return horarioBase;
        }
        return horarioBase + " | a cada " + intervaloHoras + "h";
    }

    private void garantirAdministracoesDoDia(LocalDate data) {
        List<Medicamento> medicamentos = medicamentoDAO.listarTodos();
        List<AdministracaoMedicamento> administracoesExistentes = medicamentoDAO.listarAdministracoesPorData(data);
        Map<String, AdministracaoMedicamento> administracaoPorChave = new HashMap<>();
        for (AdministracaoMedicamento administracao : administracoesExistentes) {
            if (administracao.getMedicamento() == null || administracao.getMedicamento().getId() == null) {
                continue;
            }
            administracaoPorChave.put(chaveAdministracao(
                    administracao.getMedicamento().getId(),
                    horarioAdministracao(administracao)), administracao);
        }

        for (Medicamento medicamento : medicamentos) {
            Idoso idoso = medicamento.getIdoso();
            if (medicamento.getId() == null || idoso == null || isMedicamentoInativo(medicamento)) {
                continue;
            }

            for (LocalTime horarioProgramado : gerarHorariosProgramadosDoDia(medicamento, data)) {
                String chave = chaveAdministracao(medicamento.getId(), horarioProgramado);
                if (administracaoPorChave.containsKey(chave)) {
                    continue;
                }

                AdministracaoMedicamento administracao = new AdministracaoMedicamento();
                administracao.setMedicamento(medicamento);
                administracao.setData(data);
                administracao.setHorarioPrevisto(horarioProgramado);
                administracao.setStatus(StatusMedicamento.PENDENTE);
                medicamentoDAO.salvarAdministracao(administracao);
            }
        }
    }

    private void atualizarAtrasosAutomaticamente(LocalDate data) {
        List<AdministracaoMedicamento> administracoes = medicamentoDAO.listarAdministracoesPorData(data);
        LocalDateTime agora = agoraSupplier.get();
        for (AdministracaoMedicamento administracao : administracoes) {
            if (administracao == null
                    || administracao.getMedicamento() == null
                    || administracao.getStatus() == StatusMedicamento.TOMADO
                    || administracao.getStatus() == StatusMedicamento.RECUSADO
                    || administracao.getStatus() == StatusMedicamento.CANCELADO) {
                continue;
            }

            if (estaAtrasado(administracao, agora)) {
                if (administracao.getStatus() != StatusMedicamento.ATRASADO) {
                    administracao.setStatus(StatusMedicamento.ATRASADO);
                    medicamentoDAO.atualizarAdministracao(administracao);
                }
            } else if (administracao.getStatus() == StatusMedicamento.ATRASADO && !data.isBefore(agora.toLocalDate())) {
                administracao.setStatus(StatusMedicamento.PENDENTE);
                medicamentoDAO.atualizarAdministracao(administracao);
            }
        }
    }

    private boolean estaAtrasado(AdministracaoMedicamento administracao, LocalDateTime agora) {
        LocalDateTime dataHoraPrevista = dataHoraPrevista(administracao);
        if (dataHoraPrevista == null) {
            return false;
        }

        LocalDateTime limiteAtraso = dataHoraPrevista.plusMinutes(MINUTOS_PARA_ATRASO);
        return !agora.isBefore(limiteAtraso);
    }

    private void validarJanelaParaMarcacao(AdministracaoMedicamento administracao) {
        LocalDateTime agora = agoraSupplier.get();
        LocalDateTime dataHoraPrevista = dataHoraPrevista(administracao);
        if (dataHoraPrevista == null) {
            return;
        }

        LocalDateTime inicioJanela = dataHoraPrevista.minusMinutes(MINUTOS_ANTES_DA_JANELA);
        LocalDateTime fimJanela = dataHoraPrevista.plusMinutes(MINUTOS_DEPOIS_DA_JANELA);
        if (agora.isBefore(inicioJanela) || agora.isAfter(fimJanela)) {
            throw new IllegalArgumentException("A marcacao so pode ser feita entre "
                    + HORARIO_FORMATTER.format(inicioJanela.toLocalTime()) + " e "
                    + HORARIO_FORMATTER.format(fimJanela.toLocalTime())
                    + " para a dose prevista as " + HORARIO_FORMATTER.format(dataHoraPrevista.toLocalTime()) + ".");
        }
    }

    private void validarJanelaParaMarcacaoSeNecessario(AdministracaoMedicamento administracao) {
        if (administracao != null && administracao.getStatus() == StatusMedicamento.ATRASADO) {
            return;
        }
        validarJanelaParaMarcacao(administracao);
    }

    private void validarDosePendenteOuAtrasadaParaMarcacao(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return;
        }
        StatusMedicamento status = administracao.getStatus();
        if (status == StatusMedicamento.TOMADO) {
            throw new IllegalArgumentException("Essa dose ja foi marcada como tomada.");
        }
        if (status == StatusMedicamento.RECUSADO) {
            throw new IllegalArgumentException("Essa dose ja foi marcada como recusada.");
        }
        if (status == StatusMedicamento.CANCELADO) {
            throw new IllegalArgumentException("Doses canceladas nao podem ser marcadas como tomadas ou recusadas.");
        }
    }

    private void aplicarRegrasAtualizacao(AdministracaoMedicamento administracao) {
        if (administracao.getStatus() == null) {
            administracao.setStatus(StatusMedicamento.PENDENTE);
        }
        if (administracao.getStatus() == StatusMedicamento.TOMADO || administracao.getStatus() == StatusMedicamento.RECUSADO) {
            if (administracao.getMotivoCancelamento() != null && administracao.getMotivoCancelamento().isBlank()) {
                administracao.setMotivoCancelamento(null);
            }
            if (administracao.getStatus() == StatusMedicamento.RECUSADO) {
                administracao.setMotivoCancelamento(null);
            }
            if (administracao.getHorarioReal() == null) {
                administracao.setHorarioReal(agoraSupplier.get().toLocalTime().withSecond(0).withNano(0));
            }
            preencherResponsavel(administracao);
            return;
        }
        if (administracao.getStatus() == StatusMedicamento.CANCELADO) {
            administracao.setHorarioReal(null);
            return;
        }
        administracao.setHorarioReal(null);
        administracao.setMotivoCancelamento(null);
    }

    private void validarAdministracao(AdministracaoMedicamento administracao) {
        if (administracao == null || administracao.getMedicamento() == null) {
            throw new IllegalArgumentException("Administracao de medicamento invalida.");
        }
        if (administracao.getData() == null) {
            administracao.setData(agoraSupplier.get().toLocalDate());
        }
        if (administracao.getHorarioPrevisto() == null && administracao.getMedicamento().getHorarioPrescrito() != null) {
            administracao.setHorarioPrevisto(administracao.getMedicamento().getHorarioPrescrito());
        }
    }

    private String validarJustificativaAdministracao(String justificativa, String mensagemObrigatoria) {
        String justificativaNormalizada = justificativa != null ? justificativa.trim() : "";
        if (justificativaNormalizada.isEmpty()) {
            throw new IllegalArgumentException(mensagemObrigatoria);
        }
        if (justificativaNormalizada.length() > 500) {
            throw new IllegalArgumentException("A justificativa deve ter no maximo 500 caracteres.");
        }
        return justificativaNormalizada;
    }

    private Medicamento prepararMedicamento(Medicamento medicamento, boolean ativo) {
        if (medicamento == null) {
            throw new IllegalArgumentException("Medicamento invalido.");
        }
        if (medicamento.getIdoso() == null || medicamento.getIdoso().getId() == null) {
            throw new IllegalArgumentException("Selecione o idoso do medicamento.");
        }
        if (medicamento.getNome() == null || medicamento.getNome().trim().length() < 2) {
            throw new IllegalArgumentException("Informe o nome do medicamento.");
        }
        if (medicamento.getDosagem() == null || medicamento.getDosagem().trim().isEmpty()) {
            throw new IllegalArgumentException("Informe a dosagem do medicamento.");
        }
        if (medicamento.getHorarioPrescrito() == null) {
            throw new IllegalArgumentException("Informe o horario inicial do medicamento.");
        }
        if (medicamento.getDataInicio() == null) {
            throw new IllegalArgumentException("Informe a data de inicio do medicamento.");
        }
        Integer intervaloHoras = normalizarIntervaloHoras(medicamento.getIntervaloHoras());
        if (medicamento.getObservacoes() != null && medicamento.getObservacoes().length() > 1000) {
            throw new IllegalArgumentException("As observacoes devem ter no maximo 1000 caracteres.");
        }

        Medicamento preparado = new Medicamento();
        preparado.setNome(medicamento.getNome().trim());
        preparado.setDosagem(medicamento.getDosagem().trim());
        preparado.setHorarioPrescrito(medicamento.getHorarioPrescrito());
        preparado.setDataInicio(medicamento.getDataInicio());
        preparado.setIntervaloHoras(intervaloHoras);
        preparado.setObservacoes(medicamento.getObservacoes() != null ? medicamento.getObservacoes().trim() : null);
        preparado.setIdoso(medicamento.getIdoso());
        preparado.setAtivo(ativo);
        return preparado;
    }

    private Integer normalizarIntervaloHoras(Integer intervaloHoras) {
        if (intervaloHoras == null) {
            return null;
        }
        if (intervaloHoras < 1 || intervaloHoras > 24) {
            throw new IllegalArgumentException("O intervalo deve estar entre 1 e 24 horas.");
        }
        return intervaloHoras == 24 ? null : intervaloHoras;
    }

    private List<LocalTime> gerarHorariosProgramadosDoDia(Medicamento medicamento, LocalDate data) {
        List<LocalTime> horarios = new ArrayList<>();
        if (medicamento == null || medicamento.getHorarioPrescrito() == null
                || medicamento.getDataInicio() == null || data == null) {
            return horarios;
        }

        if (data.isBefore(medicamento.getDataInicio())) {
            return horarios;
        }

        Integer intervaloHoras = medicamento.getIntervaloHoras();
        if (intervaloHoras == null) {
            horarios.add(medicamento.getHorarioPrescrito());
            return horarios;
        }

        LocalDateTime inicioProgramacao = LocalDateTime.of(medicamento.getDataInicio(), medicamento.getHorarioPrescrito());
        LocalDateTime inicioDia = data.atStartOfDay();
        LocalDateTime fimDia = data.plusDays(1).atStartOfDay();
        long intervaloMinutos = intervaloHoras.longValue() * 60L;

        LocalDateTime doseAtual = inicioProgramacao;
        if (doseAtual.isBefore(inicioDia)) {
            long minutosAteInicioDoDia = Duration.between(doseAtual, inicioDia).toMinutes();
            long saltos = minutosAteInicioDoDia / intervaloMinutos;
            if (minutosAteInicioDoDia % intervaloMinutos != 0) {
                saltos++;
            }
            doseAtual = doseAtual.plusMinutes(saltos * intervaloMinutos);
        }

        while (!doseAtual.isBefore(inicioDia) && doseAtual.isBefore(fimDia)) {
            horarios.add(doseAtual.toLocalTime());
            doseAtual = doseAtual.plusMinutes(intervaloMinutos);
        }
        return horarios;
    }

    private LocalTime horarioAdministracao(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return null;
        }
        if (administracao.getHorarioPrevisto() != null) {
            return administracao.getHorarioPrevisto();
        }
        return administracao.getMedicamento() != null ? administracao.getMedicamento().getHorarioPrescrito() : null;
    }

    private LocalDateTime dataHoraPrevista(AdministracaoMedicamento administracao) {
        LocalTime horarioPrevisto = horarioAdministracao(administracao);
        if (administracao == null || administracao.getData() == null
                || administracao.getMedicamento() == null || horarioPrevisto == null) {
            return null;
        }
        return LocalDateTime.of(administracao.getData(), horarioPrevisto);
    }

    private String chaveAdministracao(Long medicamentoId, LocalTime horario) {
        return medicamentoId + "|" + (horario != null ? horario.toString() : "sem-horario");
    }

    private boolean isMedicamentoInativo(Medicamento medicamento) {
        return medicamento != null && Boolean.FALSE.equals(medicamento.getAtivo());
    }

    private boolean isAdministracaoOcultaPorMedicamentoInativo(AdministracaoMedicamento administracao) {
        if (administracao == null || administracao.getMedicamento() == null) {
            return false;
        }
        if (!isMedicamentoInativo(administracao.getMedicamento())) {
            return false;
        }
        StatusMedicamento status = administracao.getStatus();
        return status != StatusMedicamento.TOMADO
                && status != StatusMedicamento.RECUSADO
                && status != StatusMedicamento.CANCELADO;
    }

    private boolean isIntercorrenciaMedicacao(AdministracaoMedicamento administracao) {
        if (administracao == null || administracao.getStatus() == null) {
            return false;
        }

        if (administracao.getStatus() == StatusMedicamento.CANCELADO
                || administracao.getStatus() == StatusMedicamento.ATRASADO) {
            return true;
        }

        return administracao.getStatus() == StatusMedicamento.TOMADO
                && administracao.getMotivoCancelamento() != null
                && !administracao.getMotivoCancelamento().isBlank();
    }

    private void preencherResponsavel(AdministracaoMedicamento administracao) {
        Usuario usuarioLogado = SessionManager.getUsuarioLogado();
        if (usuarioLogado != null) {
            administracao.setResponsavel(usuarioLogado);
        }
    }

    private void validarPermissao(PerfilUsuario... perfisPermitidos) {
        if (!SessionManager.temPerfil(perfisPermitidos)) {
            throw new IllegalStateException("Voce nao tem permissao para realizar esta operacao de medicamento.");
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
}
