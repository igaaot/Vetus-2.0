package br.com.vetus.dao;

import br.com.vetus.model.HorarioPadraoMedicamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import java.time.LocalTime;
import java.util.List;

public class HorarioPadraoMedicamentoDAO extends BaseDAO<HorarioPadraoMedicamento> {
    private static final Logger logger = LoggerFactory.getLogger(HorarioPadraoMedicamentoDAO.class);

    public HorarioPadraoMedicamentoDAO() {
        super(HorarioPadraoMedicamento.class);
    }

    @Override
    public List<HorarioPadraoMedicamento> listarTodos() {
        EntityManager em = getEntityManager();
        try {
            return em.createQuery(
                            "SELECT h FROM HorarioPadraoMedicamento h ORDER BY h.horario",
                            HorarioPadraoMedicamento.class)
                    .getResultList();
        } catch (Exception e) {
            logger.error("Erro ao listar horários padrão de medicamentos: {}", e.getMessage());
            return List.of();
        } finally {
            em.close();
        }
    }

    public boolean existePorHorario(LocalTime horario) {
        EntityManager em = getEntityManager();
        try {
            Long total = em.createQuery(
                            "SELECT COUNT(h) FROM HorarioPadraoMedicamento h WHERE h.horario = :horario",
                            Long.class)
                    .setParameter("horario", horario)
                    .getSingleResult();
            return total > 0;
        } catch (Exception e) {
            logger.error("Erro ao verificar horário padrão de medicamento: {}", e.getMessage());
            return false;
        } finally {
            em.close();
        }
    }
}
