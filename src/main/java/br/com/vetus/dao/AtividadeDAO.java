package br.com.vetus.dao;

import br.com.vetus.model.Atividade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.List;

public class AtividadeDAO extends BaseDAO<Atividade> {
    private static final Logger logger = LoggerFactory.getLogger(AtividadeDAO.class);

    public AtividadeDAO() {
        super(Atividade.class);
    }

    @Override
    public List<Atividade> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "ORDER BY a.padrao DESC, a.dataReferencia DESC, a.horario, a.descricao",
                            Atividade.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar atividades: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Atividade> listarPorData(LocalDate data) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = false AND a.dataReferencia = :data " +
                                    "ORDER BY a.horario, a.descricao",
                            Atividade.class)
                    .setParameter("data", data)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar atividades por data {}: {}", data, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Atividade> listarPorDataEIdoso(LocalDate data, Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = false AND a.dataReferencia = :data AND a.idoso.id = :idosoId " +
                                    "ORDER BY a.horario, a.descricao",
                            Atividade.class)
                    .setParameter("data", data)
                    .setParameter("idosoId", idosoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar atividades por data {} e idoso {}: {}", data, idosoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public Atividade buscarPorDataIdosoECodigo(LocalDate data, Long idosoId, String codigoPadrao) {
        EntityManager em = getEntityManager();
        try {
            List<Atividade> resultado = em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = false AND a.dataReferencia = :data AND a.idoso.id = :idosoId " +
                                    "AND a.codigoPadrao = :codigoPadrao",
                            Atividade.class)
                    .setParameter("data", data)
                    .setParameter("idosoId", idosoId)
                    .setParameter("codigoPadrao", codigoPadrao)
                    .setMaxResults(1)
                    .getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar atividade do dia por codigo {}: {}", codigoPadrao, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public List<Atividade> listarPadroes() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = true ORDER BY a.horario, a.descricao",
                            Atividade.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar atividades padrao: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Atividade> listarPadroesPorIdoso(Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = true AND (a.idoso.id = :idosoId OR a.idoso IS NULL) " +
                                    "ORDER BY a.horario, a.descricao",
                            Atividade.class)
                    .setParameter("idosoId", idosoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar atividades padrao do idoso {}: {}", idosoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public Atividade buscarPadraoPorCodigoEIdoso(String codigoPadrao, Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            String jpql = idosoId == null
                    ? "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel WHERE a.padrao = true AND a.idoso IS NULL AND a.codigoPadrao = :codigoPadrao"
                    : "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel WHERE a.padrao = true AND a.idoso.id = :idosoId AND a.codigoPadrao = :codigoPadrao";
            TypedQuery<Atividade> query = em.createQuery(jpql, Atividade.class)
                    .setParameter("codigoPadrao", codigoPadrao)
                    .setMaxResults(1);
            if (idosoId != null) {
                query.setParameter("idosoId", idosoId);
            }
            List<Atividade> resultado = query.getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar padrao {} para idoso {}: {}", codigoPadrao, idosoId, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public List<Atividade> listarHistorico() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = false ORDER BY a.dataReferencia DESC, a.horario, a.descricao",
                            Atividade.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar historico de atividades: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Atividade> listarHistoricoPorIdoso(Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Atividade a LEFT JOIN FETCH a.idoso LEFT JOIN FETCH a.responsavel " +
                                    "WHERE a.padrao = false AND a.idoso.id = :idosoId " +
                                    "ORDER BY a.dataReferencia DESC, a.horario, a.descricao",
                            Atividade.class)
                    .setParameter("idosoId", idosoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar historico de atividades do idoso {}: {}", idosoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }
}
