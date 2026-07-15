package br.com.vetus.dao;

import br.com.vetus.model.Quarto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import java.util.List;

public class QuartoDAO extends BaseDAO<Quarto> {
    private static final Logger logger = LoggerFactory.getLogger(QuartoDAO.class);

    public QuartoDAO() { super(Quarto.class); }

    @Override
    public List<Quarto> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT q FROM Quarto q ORDER BY q.numero", Quarto.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar quartos: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public Quarto buscarPorNumero(String numero) {
        EntityManager em = getEntityManager();
        try {
            List<Quarto> result = em.createQuery(
                    "SELECT q FROM Quarto q WHERE q.numero = :numero", Quarto.class)
                    .setParameter("numero", numero)
                    .getResultList();
            return result.isEmpty() ? null : result.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar quarto por número {}: {}", numero, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public long contarQuartosOcupados() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                    "SELECT COUNT(DISTINCT q) FROM Quarto q JOIN q.listaIdosos i WHERE q.ativo = true", Long.class)
                    .getSingleResult();
        } catch (Exception e) {
            logger.error("Erro ao contar quartos ocupados: {}", e.getMessage());
            return 0;
        } finally {
            em.close();
        }
    }

    public List<Quarto> listarAtivos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery("SELECT q FROM Quarto q WHERE q.ativo = true", Quarto.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar quartos ativos: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }
}
