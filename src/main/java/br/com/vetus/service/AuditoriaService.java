package br.com.vetus.service;

import br.com.vetus.dao.AuditoriaDAO;
import br.com.vetus.model.Auditoria;
import br.com.vetus.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class AuditoriaService {
    private static final Logger logger = LoggerFactory.getLogger(AuditoriaService.class);
    private final AuditoriaDAO auditoriaDAO;

    public AuditoriaService() {
        this(new AuditoriaDAO());
    }

    public AuditoriaService(AuditoriaDAO auditoriaDAO) {
        this.auditoriaDAO = auditoriaDAO;
    }

    public void registrarAcao(Usuario usuario, String acao) {
        try {
            if (usuario == null || usuario.getId() == null) {
                logger.debug("Auditoria ignorada: usu\u00e1rio nulo ou sem ID persistido para a\u00e7\u00e3o: {}", acao);
                return;
            }

            Auditoria auditoria = new Auditoria();
            auditoria.setUsuario(usuario);
            auditoria.setAcao(acao);
            auditoria.setDataHora(LocalDateTime.now());
            auditoriaDAO.salvar(auditoria);
            logger.info("A\u00e7\u00e3o registrada: {} por {}", acao, usuario.getNome());
        } catch (Exception e) {
            logger.warn("Falha ao registrar auditoria (opera\u00e7\u00e3o principal n\u00e3o afetada): {}", e.getMessage());
        }
    }

    public List<Auditoria> listarTodas() {
        try {
            return auditoriaDAO.listarTodos();
        } catch (Exception e) {
            logger.warn("Falha ao listar auditorias: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
