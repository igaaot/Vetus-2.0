package br.com.vetus.dao;

import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.StatusMedicamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import java.time.LocalDate;
import java.util.List;

public class MedicamentoDAO extends BaseDAO<Medicamento> {
    private static final Logger logger = LoggerFactory.getLogger(MedicamentoDAO.class);

    public MedicamentoDAO() { super(Medicamento.class); }

    @Override
    public List<Medicamento> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT m FROM Medicamento m LEFT JOIN FETCH m.idoso " +
                                    "ORDER BY COALESCE(m.ativo, true) DESC, m.horarioPrescrito, m.intervaloHoras, m.nome",
                            Medicamento.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar medicamentos: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<Medicamento> listarPorIdoso(Long idosoId) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT m FROM Medicamento m LEFT JOIN FETCH m.idoso " +
                                    "WHERE m.idoso.id = :idosoId " +
                                    "ORDER BY COALESCE(m.ativo, true) DESC, m.horarioPrescrito, m.intervaloHoras, m.nome",
                            Medicamento.class)
                    .setParameter("idosoId", idosoId)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar medicamentos por idoso {}: {}", idosoId, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public Medicamento buscarPorIdDetalhado(Long medicamentoId) {
        EntityManager em = getEntityManager();
        try {
            List<Medicamento> resultado = em.createQuery(
                            "SELECT m FROM Medicamento m LEFT JOIN FETCH m.idoso WHERE m.id = :medicamentoId",
                            Medicamento.class)
                    .setParameter("medicamentoId", medicamentoId)
                    .setMaxResults(1)
                    .getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } catch (Exception e) {
            logger.error("Erro ao buscar medicamento detalhado {}: {}", medicamentoId, e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public void salvarAdministracao(AdministracaoMedicamento administracao) {
        EntityManager em = getEntityManager();
        EntityTransaction tx = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            em.persist(administracao);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            logger.error("Erro ao salvar administra\u00e7\u00e3o de medicamento: {}", e.getMessage());
            throw new RuntimeException("Erro ao salvar administra\u00e7\u00e3o", e);
        } finally {
            em.close();
        }
    }

    public void atualizarAdministracao(AdministracaoMedicamento administracao) {
        EntityManager em = getEntityManager();
        EntityTransaction tx = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            em.merge(administracao);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            logger.error("Erro ao atualizar administra\u00e7\u00e3o de medicamento: {}", e.getMessage());
            throw new RuntimeException("Erro ao atualizar administra\u00e7\u00e3o", e);
        } finally {
            em.close();
        }
    }

    public List<AdministracaoMedicamento> listarAdministracoesPorData(LocalDate data) {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                    "SELECT a FROM AdministracaoMedicamento a " +
                            "LEFT JOIN FETCH a.medicamento m " +
                            "LEFT JOIN FETCH m.idoso " +
                            "LEFT JOIN FETCH a.responsavel " +
                            "WHERE a.data = :data ORDER BY a.horarioPrevisto, m.horarioPrescrito, m.nome",
                    AdministracaoMedicamento.class)
                    .setParameter("data", data)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar administra\u00e7\u00f5es por data {}: {}", data, e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public List<AdministracaoMedicamento> listarHistoricoAdministracoes() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM AdministracaoMedicamento a " +
                                    "LEFT JOIN FETCH a.medicamento m " +
                                    "LEFT JOIN FETCH m.idoso " +
                                    "LEFT JOIN FETCH a.responsavel " +
                                    "ORDER BY a.data DESC, a.horarioPrevisto DESC, m.horarioPrescrito DESC, a.horarioReal DESC",
                            AdministracaoMedicamento.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar histórico de administrações: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public long contarAtrasados() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                    "SELECT COUNT(a) FROM AdministracaoMedicamento a " +
                            "JOIN a.medicamento m " +
                            "WHERE a.status = :status AND a.data = :data AND COALESCE(m.ativo, true) = true",
                    Long.class)
                    .setParameter("status", StatusMedicamento.ATRASADO)
                    .setParameter("data", LocalDate.now())
                    .getSingleResult();
        } catch (Exception e) {
            logger.error("Erro ao contar medicamentos atrasados: {}", e.getMessage());
            return 0;
        } finally {
            em.close();
        }
    }
}
