package br.com.vetus.service;

import br.com.vetus.dao.HorarioPadraoMedicamentoDAO;
import br.com.vetus.model.HorarioPadraoMedicamento;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HorarioPadraoMedicamentoService {
    private static final List<LocalTime> HORARIOS_INICIAIS = List.of(
            LocalTime.of(6, 0), LocalTime.of(8, 0), LocalTime.of(10, 0), LocalTime.of(12, 0),
            LocalTime.of(14, 0), LocalTime.of(18, 0), LocalTime.of(20, 0), LocalTime.of(22, 0));

    private final HorarioPadraoMedicamentoDAO horarioDAO;
    private final AuditoriaService auditoriaService;

    public HorarioPadraoMedicamentoService() {
        this(new HorarioPadraoMedicamentoDAO(), new AuditoriaService());
    }

    public HorarioPadraoMedicamentoService(HorarioPadraoMedicamentoDAO horarioDAO, AuditoriaService auditoriaService) {
        this.horarioDAO = horarioDAO;
        this.auditoriaService = auditoriaService;
    }

    public List<LocalTime> listarHorarios() {
        List<LocalTime> horarios = new ArrayList<>(HORARIOS_INICIAIS);
        for (HorarioPadraoMedicamento horario : horarioDAO.listarTodos()) {
            if (horario.getHorario() != null && !horarios.contains(horario.getHorario())) {
                horarios.add(horario.getHorario());
            }
        }
        horarios.sort(Comparator.naturalOrder());
        return horarios;
    }

    public void cadastrarHorario(LocalTime horario) {
        validarPermissaoAdministrador();
        if (horario == null) {
            throw new IllegalArgumentException("Informe o horário padrão do medicamento.");
        }
        if (HORARIOS_INICIAIS.contains(horario) || horarioDAO.existePorHorario(horario)) {
            throw new IllegalArgumentException("Este horário padrão já está cadastrado.");
        }

        HorarioPadraoMedicamento padrao = new HorarioPadraoMedicamento();
        padrao.setHorario(horario);
        horarioDAO.salvar(padrao);
        registrarAuditoria("Cadastrou horário padrão de medicamento: " + horario);
    }

    private void validarPermissaoAdministrador() {
        if (!SessionManager.temPerfil(PerfilUsuario.ADMINISTRADOR)) {
            throw new IllegalStateException("Apenas administradores podem definir horários padrão de medicamentos.");
        }
    }

    private void registrarAuditoria(String acao) {
        try {
            Usuario usuario = SessionManager.getUsuarioLogado();
            if (usuario != null) {
                auditoriaService.registrarAcao(usuario, acao);
            }
        } catch (Exception ignored) {
            // Auditoria não deve interromper a operação principal.
        }
    }
}
