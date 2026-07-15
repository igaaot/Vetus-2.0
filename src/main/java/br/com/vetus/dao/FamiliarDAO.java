package br.com.vetus.dao;

import br.com.vetus.model.Familiar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import java.util.List;

public class FamiliarDAO extends BaseDAO<Familiar> {
    private static final Logger logger = LoggerFactory.getLogger(FamiliarDAO.class);

    public FamiliarDAO() {
        super(Familiar.class);
    }

    @Override
    public List<Familiar> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT f FROM Familiar f LEFT JOIN FETCH f.idoso ORDER BY f.nome",
                            Familiar.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar familiares: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    @Override
    public Familiar buscarPorId(Long id) {
        EntityManager em = getEntityManager();
        try {
            List<Familiar> resultado = em.createQuery(
                            "SELECT f FROM Familiar f LEFT JOIN FETCH f.idoso WHERE f.id = :id",
                            Familiar.class)
                    .setParameter("id", id)
                    .getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar familiar por id {}: {}", id, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public List<Familiar> buscarPorIdoso(Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT f FROM Familiar f LEFT JOIN FETCH f.idoso WHERE f.idoso.id = :idosoId ORDER BY f.nome",
                            Familiar.class)
                    .setParameter("idosoId", idosoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao buscar familiares do idoso {}: {}", idosoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }
}
