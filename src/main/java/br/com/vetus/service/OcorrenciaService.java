package br.com.vetus.service;

import br.com.vetus.dao.OcorrenciaDAO;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

public class OcorrenciaService {
    private static final Logger logger = LoggerFactory.getLogger(OcorrenciaService.class);
    private final OcorrenciaDAO ocorrenciaDAO;
    private final Supplier<LocalDateTime> agoraSupplier;
    private final AuditoriaService auditoriaService;

    public OcorrenciaService() {
        this(new OcorrenciaDAO(), LocalDateTime::now, new AuditoriaService());
    }

    public OcorrenciaService(OcorrenciaDAO ocorrenciaDAO) {
        this(ocorrenciaDAO, LocalDateTime::now, new AuditoriaService());
    }

    public OcorrenciaService(OcorrenciaDAO ocorrenciaDAO, Supplier<LocalDateTime> agoraSupplier) {
        this(ocorrenciaDAO, agoraSupplier, new AuditoriaService());
    }

    public OcorrenciaService(OcorrenciaDAO ocorrenciaDAO, Supplier<LocalDateTime> agoraSupplier, AuditoriaService auditoriaService) {
        this.ocorrenciaDAO = ocorrenciaDAO;
        this.agoraSupplier = agoraSupplier;
        this.auditoriaService = auditoriaService;
    }

    public void registrarOcorrencia(Ocorrencia ocorrencia) {
        validarPermissaoEscrita();
        Ocorrencia preparada = prepararOcorrencia(ocorrencia);
        ocorrenciaDAO.salvar(preparada);
        logger.info("Ocorrência registrada para idoso ID {}",
                preparada.getIdoso() != null ? preparada.getIdoso().getId() : "N/A");
        registrarAuditoria(preparada.getResponsavel(), "Registrou ocorrência para idoso "
                + preparada.getIdoso().getNome());
    }

    public List<Ocorrencia> listarHistoricoPorIdoso(Long idosoId) {
        validarPermissaoConsulta();
        if (idosoId == null) {
            throw new IllegalArgumentException("Selecione o idoso para consultar as ocorrencias.");
        }
        return ocorrenciaDAO.listarPorIdoso(idosoId);
    }

    public List<Ocorrencia> listarRecentes(int limite) {
        validarPermissaoConsulta();
        return ocorrenciaDAO.listarRecentes(limite > 0 ? limite : 20);
    }

    public List<Ocorrencia> listarTodas() {
        validarPermissaoConsulta();
        return ocorrenciaDAO.listarTodos();
    }

    public List<Ocorrencia> listarPorData(LocalDate data) {
        validarPermissaoConsulta();
        if (data == null) {
            throw new IllegalArgumentException("Informe a data para consultar as ocorrencias.");
        }
        return ocorrenciaDAO.listarPorData(data);
    }

    private Ocorrencia prepararOcorrencia(Ocorrencia ocorrencia) {
        if (ocorrencia == null) {
            throw new IllegalArgumentException("Ocorrência inválida.");
        }
        if (ocorrencia.getIdoso() == null || ocorrencia.getIdoso().getId() == null) {
            throw new IllegalArgumentException("Selecione o idoso da ocorrência.");
        }
        if (ocorrencia.getDescricao() == null || ocorrencia.getDescricao().trim().length() < 5) {
            throw new IllegalArgumentException("Informe uma descricao com pelo menos 5 caracteres.");
        }

        Ocorrencia preparada = new Ocorrencia();
        preparada.setIdoso(ocorrencia.getIdoso());
        preparada.setDescricao(ocorrencia.getDescricao().trim());
        preparada.setData(ocorrencia.getData() != null ? ocorrencia.getData() : agoraSupplier.get());

        Usuario usuario = SessionManager.getUsuarioLogado();
        if (usuario == null) {
            throw new IllegalStateException("Não foi possível identificar o usuário responsável.");
        }
        preparada.setResponsavel(usuario);
        return preparada;
    }

    private void validarPermissaoEscrita() {
        if (!SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO)) {
            throw new IllegalStateException("Apenas enfermeiros podem registrar ocorrencias.");
        }
    }

    private void validarPermissaoConsulta() {
        if (!SessionManager.temPerfil(PerfilUsuario.ENFERMEIRO, PerfilUsuario.ADMINISTRADOR)) {
            throw new IllegalStateException("Apenas enfermeiros e administradores podem consultar ocorrencias.");
        }
    }

    private void registrarAuditoria(Usuario usuario, String acao) {
        try {
            if (usuario != null) {
                auditoriaService.registrarAcao(usuario, acao);
            }
        } catch (Exception e) {
            logger.warn("Erro ao registrar auditoria: {}", e.getMessage());
        }
    }
}
