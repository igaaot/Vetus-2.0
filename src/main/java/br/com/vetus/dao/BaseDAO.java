package br.com.vetus.dao;

import br.com.vetus.util.JPAUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import java.util.List;

public abstract class BaseDAO<T> implements GenericDAO<T> {
    private static final Logger logger = LoggerFactory.getLogger(BaseDAO.class);
    private final Class<T> classe;

    protected BaseDAO(Class<T> classe) {
        this.classe = classe;
    }

    protected EntityManager getEntityManager() {
        return JPAUtil.getEntityManager();
    }

    @Override
    public void salvar(T entidade) {
        EntityManager em = getEntityManager();
        EntityTransaction tx = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            em.persist(entidade);
            tx.commit();
            logger.debug("Entidade {} salva com sucesso", classe.getSimpleName());
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            logger.error("Erro ao salvar entidade {}: {}", classe.getSimpleName(), e.getMessage());
            throw new RuntimeException("Erro ao salvar " + classe.getSimpleName(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void atualizar(T entidade) {
        EntityManager em = getEntityManager();
        EntityTransaction tx = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            em.merge(entidade);
            tx.commit();
            logger.debug("Entidade {} atualizada com sucesso", classe.getSimpleName());
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            logger.error("Erro ao atualizar entidade {}: {}", classe.getSimpleName(), e.getMessage());
            throw new RuntimeException("Erro ao atualizar " + classe.getSimpleName(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public void excluir(Long id) {
        EntityManager em = getEntityManager();
        EntityTransaction tx = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            T entidade = em.find(classe, id);
            if (entidade != null) {
                em.remove(entidade);
                logger.debug("Entidade {} com ID {} exclu\u00edda", classe.getSimpleName(), id);
            } else {
                logger.warn("Entidade {} com ID {} n\u00e3o encontrada para exclus\u00e3o", classe.getSimpleName(), id);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            logger.error("Erro ao excluir entidade {} com ID {}: {}", classe.getSimpleName(), id, e.getMessage());
            throw new RuntimeException("Erro ao excluir " + classe.getSimpleName(), e);
        } finally {
            em.close();
        }
    }

    @Override
    public T buscarPorId(Long id) {
        EntityManager em = getEntityManager();
        try {
            return em.find(classe, id);
        } catch (Exception e) {
            logger.error("Erro ao buscar {} por ID {}: {}", classe.getSimpleName(), id, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    @Override
    public List<T> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("from " + classe.getSimpleName(), classe).getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar {}: {}", classe.getSimpleName(), e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<T> listarPaginado(int pagina, int tamanhoPagina) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("from " + classe.getSimpleName(), classe)
                    .setFirstResult(pagina * tamanhoPagina)
                    .setMaxResults(tamanhoPagina)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar {} paginado: {}", classe.getSimpleName(), e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public long contarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(e) FROM " + classe.getSimpleName() + " e", Long.class)
                    .getSingleResult();
        } catch (Exception e) {
            logger.error("Erro ao contar {}: {}", classe.getSimpleName(), e.getMessage());
            return 0;
        } finally {
            em.close();
        }
    }
}
