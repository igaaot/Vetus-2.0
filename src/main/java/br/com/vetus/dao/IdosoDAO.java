package br.com.vetus.dao;

import br.com.vetus.model.Idoso;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import java.util.List;

public class IdosoDAO extends BaseDAO<Idoso> {
    private static final Logger logger = LoggerFactory.getLogger(IdosoDAO.class);

    public IdosoDAO() {
        super(Idoso.class);
    }

    @Override
    public List<Idoso> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT i FROM Idoso i LEFT JOIN FETCH i.quarto ORDER BY i.nome",
                            Idoso.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar idosos: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    @Override
    public Idoso buscarPorId(Long id) {
        EntityManager em = getEntityManager();
        try {
            List<Idoso> resultado = em.createQuery(
                            "SELECT i FROM Idoso i LEFT JOIN FETCH i.quarto WHERE i.id = :id",
                            Idoso.class)
                    .setParameter("id", id)
                    .getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar idoso por id {}: {}", id, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public List<Idoso> buscarPorNome(String nome) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT i FROM Idoso i LEFT JOIN FETCH i.quarto WHERE LOWER(i.nome) LIKE LOWER(:nome) ORDER BY i.nome",
                            Idoso.class)
                    .setParameter("nome", "%" + nome + "%")
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao buscar idoso por nome {}: {}", nome, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public Idoso buscarPorCpf(String cpf) {
        EntityManager em = getEntityManager();
        try {
            List<Idoso> resultado = em.createQuery(
                            "SELECT i FROM Idoso i LEFT JOIN FETCH i.quarto WHERE i.cpf = :cpf",
                            Idoso.class)
                    .setParameter("cpf", cpf)
                    .getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar idoso por cpf {}: {}", cpf, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public List<Idoso> buscarPorQuarto(Long quartoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT i FROM Idoso i LEFT JOIN FETCH i.quarto WHERE i.quarto.id = :quartoId ORDER BY i.nome",
                            Idoso.class)
                    .setParameter("quartoId", quartoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao buscar idosos por quarto {}: {}", quartoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public long contarPorQuarto(Long quartoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(i) FROM Idoso i WHERE i.quarto.id = :quartoId", Long.class)
                    .setParameter("quartoId", quartoId)
                    .getSingleResult();
        } catch (Exception e) {
            logger.error("Erro ao contar idosos por quarto {}: {}", quartoId, e.getMessage());
            return 0;
        } finally {
            em.close();
        }
    }

    public List<Idoso> listarSemQuarto() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT i FROM Idoso i WHERE i.quarto IS NULL ORDER BY i.nome",
                            Idoso.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar idosos sem quarto: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }
}
