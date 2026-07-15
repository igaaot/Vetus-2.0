package br.com.vetus.service;

import br.com.vetus.dao.FamiliarDAO;
import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.model.Familiar;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class FamiliarService {
    private static final Logger logger = LoggerFactory.getLogger(FamiliarService.class);
    private final FamiliarDAO familiarDAO;
    private final IdosoDAO idosoDAO;
    private final AuditoriaService auditoriaService;

    public FamiliarService() {
        this(new FamiliarDAO(), new IdosoDAO(), new AuditoriaService());
    }

    public FamiliarService(FamiliarDAO familiarDAO, IdosoDAO idosoDAO, AuditoriaService auditoriaService) {
        this.familiarDAO = familiarDAO;
        this.idosoDAO = idosoDAO;
        this.auditoriaService = auditoriaService;
    }

    public void cadastrarFamiliar(Familiar familiar) {
        validarPermissaoEscrita();
        validarFamiliar(familiar);
        validarIdosoVinculado(familiar);
        familiarDAO.salvar(familiar);
        logger.info("Familiar cadastrado: {} (idoso: {})", familiar.getNome(),
                familiar.getIdoso() != null ? familiar.getIdoso().getNome() : "N/A");
        registrarAuditoria("Cadastrou familiar: " + familiar.getNome()
                + " vinculado ao idoso: " + (familiar.getIdoso() != null ? familiar.getIdoso().getNome() : "N/A"));
    }

    public void atualizarFamiliar(Familiar familiar) {
        validarPermissaoEscrita();
        validarFamiliar(familiar);
        validarIdosoVinculado(familiar);
        familiarDAO.atualizar(familiar);
        logger.info("Familiar atualizado: {}", familiar.getNome());
        registrarAuditoria("Editou familiar: " + familiar.getNome());
    }

    public void excluirFamiliar(Long id) {
        validarPermissaoEscrita();
        Familiar familiar = familiarDAO.buscarPorId(id);
        String nomeFamiliar = familiar != null ? familiar.getNome() : "ID " + id;
        familiarDAO.excluir(id);
        logger.info("Familiar excluído: {}", nomeFamiliar);
        registrarAuditoria("Excluiu familiar: " + nomeFamiliar);
    }

    public List<Familiar> listarPorIdoso(Long idosoId) {
        return familiarDAO.buscarPorIdoso(idosoId);
    }

    public Familiar buscarPorId(Long id) {
        return familiarDAO.buscarPorId(id);
    }

    public List<Familiar> listarTodos() {
        return familiarDAO.listarTodos();
    }

    private void validarPermissaoEscrita() {
        if (!SessionManager.temPerfil(PerfilUsuario.RECEPCIONISTA)) {
            logger.warn("Tentativa de opera\u00e7\u00e3o sem permiss\u00e3o por: {}",
                    SessionManager.getUsuarioLogado() != null ? SessionManager.getUsuarioLogado().getNome() : "desconhecido");
            throw new IllegalStateException("Acesso negado. Apenas recepcionistas podem cadastrar, editar ou excluir familiares.");
        }
    }

    private void validarFamiliar(Familiar familiar) {
        if (familiar == null) {
            throw new IllegalArgumentException("Familiar não pode ser nulo.");
        }
        if (familiar.getNome() == null || familiar.getNome().trim().isEmpty()) {
            throw new IllegalArgumentException("Nome do familiar é obrigatório.");
        }
        if (familiar.getTelefone() == null || familiar.getTelefone().trim().isEmpty()) {
            throw new IllegalArgumentException("Telefone do familiar é obrigatório.");
        }
        if (familiar.getEmail() == null || familiar.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("E-mail do familiar é obrigatório.");
        }
        if (familiar.getParentesco() == null || familiar.getParentesco().trim().isEmpty()) {
            throw new IllegalArgumentException("Parentesco é obrigatório.");
        }
    }

    private void validarIdosoVinculado(Familiar familiar) {
        if (familiar.getIdoso() == null || familiar.getIdoso().getId() == null) {
            throw new IllegalArgumentException("Familiar deve estar vinculado a um idoso.");
        }
        Idoso idoso = idosoDAO.buscarPorId(familiar.getIdoso().getId());
        if (idoso == null) {
            throw new IllegalArgumentException("Idoso vinculado não encontrado no sistema.");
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
