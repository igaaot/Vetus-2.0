package br.com.vetus.service;

import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.dao.QuartoDAO;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class QuartoService {
    private static final Logger logger = LoggerFactory.getLogger(QuartoService.class);
    private final QuartoDAO quartoDAO;
    private final IdosoDAO idosoDAO;
    private final AuditoriaService auditoriaService;

    public QuartoService() {
        this(new QuartoDAO(), new IdosoDAO(), new AuditoriaService());
    }

    public QuartoService(QuartoDAO quartoDAO) {
        this(quartoDAO, new IdosoDAO(), new AuditoriaService());
    }

    public QuartoService(QuartoDAO quartoDAO, AuditoriaService auditoriaService) {
        this(quartoDAO, new IdosoDAO(), auditoriaService);
    }

    public QuartoService(QuartoDAO quartoDAO, IdosoDAO idosoDAO, AuditoriaService auditoriaService) {
        this.quartoDAO = quartoDAO;
        this.idosoDAO = idosoDAO;
        this.auditoriaService = auditoriaService;
    }

    public void cadastrarQuarto(Quarto quarto) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        Quarto existente = quartoDAO.buscarPorNumero(quarto.getNumero());
        if (existente != null) {
            throw new IllegalArgumentException("Já existe um quarto com o número: " + quarto.getNumero());
        }
        quarto.setAtivo(true);
        quartoDAO.salvar(quarto);
        logger.info("Quarto cadastrado: {}", quarto.getNumero());
        registrarAuditoria("Cadastrou quarto: " + quarto.getNumero());
    }

    public void editarQuarto(Quarto quarto) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        Quarto existente = quartoDAO.buscarPorNumero(quarto.getNumero());
        if (existente != null && !existente.getId().equals(quarto.getId())) {
            throw new IllegalArgumentException("Já existe outro quarto com o número: " + quarto.getNumero());
        }
        quartoDAO.atualizar(quarto);
        logger.info("Quarto editado: {}", quarto.getNumero());
        registrarAuditoria("Editou quarto: " + quarto.getNumero());
    }

    public void ativarDesativarQuarto(Long id) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        Quarto quarto = quartoDAO.buscarPorId(id);
        if (quarto == null) {
            throw new IllegalArgumentException("Quarto não encontrado.");
        }
        quarto.setAtivo(!quarto.isAtivo());
        quartoDAO.atualizar(quarto);
        String status = quarto.isAtivo() ? "ativado" : "desativado";
        logger.info("Quarto {} {}", quarto.getNumero(), status);
        registrarAuditoria("Quarto " + quarto.getNumero() + " " + status);
    }

    public void excluirQuarto(Long id) {
        validarPermissao(PerfilUsuario.ADMINISTRADOR);
        Quarto quarto = quartoDAO.buscarPorId(id);
        String numQuarto = quarto != null ? quarto.getNumero() : "ID " + id;
        if (quarto != null) {
            long totalIdosos = idosoDAO.contarPorQuarto(id);
            if (totalIdosos > 0) {
                throw new IllegalStateException("Não é possível excluir o quarto " + numQuarto 
                        + " pois possui " + totalIdosos + " idoso(s) vinculado(s).");
            }
        }
        quartoDAO.excluir(id);
        logger.info("Quarto excluído: {}", numQuarto);
        registrarAuditoria("Excluiu quarto: " + numQuarto);
    }

    public List<Quarto> listarTodos() {
        return quartoDAO.listarTodos();
    }

    public Quarto buscarPorId(Long id) {
        return quartoDAO.buscarPorId(id);
    }

    public Quarto buscarPorNumero(String numero) {
        return quartoDAO.buscarPorNumero(numero);
    }

    public boolean verificarCapacidadeDisponivel(Long quartoId) {
        Quarto quarto = quartoDAO.buscarPorId(quartoId);
        if (quarto != null) {
            long ocupacao = idosoDAO.contarPorQuarto(quartoId);
            return ocupacao < quarto.getCapacidadeMaxima();
        }
        return false;
    }

    public List<Idoso> listarIdososPorQuarto(Long quartoId) {
        return idosoDAO.buscarPorQuarto(quartoId);
    }

    public List<Quarto> listarQuartosComOcupacao() {
        return quartoDAO.listarTodos();
    }

    public List<Quarto> listarAtivos() {
        return quartoDAO.listarAtivos();
    }

    public List<Quarto> listarAtivosComCapacidade() {
        List<Quarto> ativos = quartoDAO.listarAtivos();
        List<Quarto> comCapacidade = new ArrayList<>();
        for (Quarto q : ativos) {
            long ocupacao = idosoDAO.contarPorQuarto(q.getId());
            if (ocupacao < q.getCapacidadeMaxima()) {
                comCapacidade.add(q);
            }
        }
        return comCapacidade;
    }

    public long contarQuartos() {
        return quartoDAO.contarTodos();
    }

    public long contarQuartosOcupados() {
        return quartoDAO.contarQuartosOcupados();
    }

    private void validarPermissao(PerfilUsuario... perfisPermitidos) {
        if (!SessionManager.temPerfil(perfisPermitidos)) {
            throw new IllegalStateException("Você não tem permissão para realizar esta operação.");
        }
    }

    private void registrarAuditoria(String acao) {
        try {
            Usuario usuarioLogado = SessionManager.getUsuarioLogado();
            if (usuarioLogado != null) {
                auditoriaService.registrarAcao(usuarioLogado, acao);
            }
        } catch (Exception e) {
            logger.warn("Erro ao registrar auditoria: {}", e.getMessage());
        }
    }
}
