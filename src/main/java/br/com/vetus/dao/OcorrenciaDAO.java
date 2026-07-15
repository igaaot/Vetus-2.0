package br.com.vetus.dao;

import br.com.vetus.model.Ocorrencia;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class OcorrenciaDAO extends BaseDAO<Ocorrencia> {
    private static final Logger logger = LoggerFactory.getLogger(OcorrenciaDAO.class);

    public OcorrenciaDAO() { super(Ocorrencia.class); }

    @Override
    public List<Ocorrencia> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT o FROM Ocorrencia o " +
                                    "LEFT JOIN FETCH o.idoso " +
                                    "LEFT JOIN FETCH o.responsavel " +
                                    "ORDER BY o.data DESC",
                            Ocorrencia.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar ocorrencias: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }
    
    public List<Ocorrencia> listarPorIdoso(Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT o FROM Ocorrencia o " +
                                    "LEFT JOIN FETCH o.idoso " +
                                    "LEFT JOIN FETCH o.responsavel " +
                                    "WHERE o.idoso.id = :idosoId ORDER BY o.data DESC",
                            Ocorrencia.class)
                    .setParameter("idosoId", idosoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar ocorr\u00eancias por idoso {}: {}", idosoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Ocorrencia> listarRecentes(int limite) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT o FROM Ocorrencia o " +
                                    "LEFT JOIN FETCH o.idoso " +
                                    "LEFT JOIN FETCH o.responsavel " +
                                    "ORDER BY o.data DESC",
                            Ocorrencia.class)
                    .setMaxResults(limite)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar ocorr\u00eancias recentes: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Ocorrencia> listarPorData(LocalDate data) {
        EntityManager em = getEntityManager();
        try {
            LocalDateTime inicio = data.atStartOfDay();
            LocalDateTime fim = data.plusDays(1).atStartOfDay();
            return em.createQuery(
                            "SELECT o FROM Ocorrencia o " +
                                    "LEFT JOIN FETCH o.idoso " +
                                    "LEFT JOIN FETCH o.responsavel " +
                                    "WHERE o.data >= :inicio AND o.data < :fim ORDER BY o.data DESC",
                            Ocorrencia.class)
                    .setParameter("inicio", inicio)
                    .setParameter("fim", fim)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar ocorrencias por data {}: {}", data, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }
}
