package br.com.vetus.dao;

import br.com.vetus.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import java.util.List;

public class UsuarioDAO extends BaseDAO<Usuario> {
    private static final Logger logger = LoggerFactory.getLogger(UsuarioDAO.class);

    public UsuarioDAO() {
        super(Usuario.class);
    }

    public Usuario buscarPorEmail(String email) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT u FROM Usuario u WHERE u.email = :email", Usuario.class)
                    .setParameter("email", email)
                    .getSingleResult();
        } catch (NoResultException e) {
            logger.debug("Usu\u00e1rio n\u00e3o encontrado com email: {}", email);
            return null;
        } catch (Exception e) {
            logger.error("Erro ao buscar usu\u00e1rio por email {}: {}", email, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    @Override
    public List<Usuario> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT u FROM Usuario u ORDER BY u.nome", Usuario.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar usuarios: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public long contarAtivos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(u) FROM Usuario u WHERE u.ativo = true", Long.class)
                    .getSingleResult();
        } catch (Exception e) {
            logger.error("Erro ao contar usu\u00e1rios ativos: {}", e.getMessage());
            return 0;
        } finally {
            em.close();
        }
    }
}
