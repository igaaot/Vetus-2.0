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

import java.time.LocalDate;
import java.util.List;

public class IdosoService {
    private static final Logger logger = LoggerFactory.getLogger(IdosoService.class);
    private final IdosoDAO idosoDAO;
    private final QuartoDAO quartoDAO;
    private final AuditoriaService auditoriaService;
    private final AtividadeService atividadeService;

    public IdosoService() {
        this(new IdosoDAO(), new QuartoDAO(), new AuditoriaService(), new AtividadeService());
    }

    public IdosoService(IdosoDAO idosoDAO, QuartoDAO quartoDAO) {
        this(idosoDAO, quartoDAO, new AuditoriaService(), new AtividadeService());
    }

    public IdosoService(IdosoDAO idosoDAO, QuartoDAO quartoDAO, AuditoriaService auditoriaService) {
        this(idosoDAO, quartoDAO, auditoriaService, new AtividadeService());
    }

    public IdosoService(IdosoDAO idosoDAO, QuartoDAO quartoDAO, AuditoriaService auditoriaService, AtividadeService atividadeService) {
        this.idosoDAO = idosoDAO;
        this.quartoDAO = quartoDAO;
        this.auditoriaService = auditoriaService;
        this.atividadeService = atividadeService;
    }

    public void cadastrarIdoso(Idoso idoso) {
        validarPermissaoEscrita();
        validarIdosoParaCadastro(idoso);
        Idoso preparado = prepararIdoso(idoso, null);
        idosoDAO.salvar(preparado);
        atividadeService.sincronizarCotidianoInicial(preparado.getId());
        logger.info("Idoso cadastrado: {}", idoso.getNome());
        registrarAuditoria("Cadastrou idoso: " + idoso.getNome());
    }

    public void atualizarIdoso(Idoso idoso) {
        validarPermissaoEscrita();
        if (idoso == null || idoso.getId() == null) {
            throw new IllegalArgumentException("Idoso inválido para atualização.");
        }

        Idoso persistido = idosoDAO.buscarPorId(idoso.getId());
        if (persistido == null) {
            throw new IllegalArgumentException("Idoso não encontrado.");
        }

        validarIdosoParaAtualizacao(idoso);
        Idoso preparado = prepararIdoso(idoso, persistido.getId());

        persistido.setNome(preparado.getNome());
        persistido.setDataNascimento(preparado.getDataNascimento());
        persistido.setCpf(preparado.getCpf());
        persistido.setQuarto(preparado.getQuarto());
        persistido.setObservacoesGerais(preparado.getObservacoesGerais());

        idosoDAO.atualizar(persistido);
        logger.info("Idoso atualizado: {}", persistido.getNome());
        registrarAuditoria("Editou idoso: " + persistido.getNome());
    }

    public void excluirIdoso(Long id) {
        validarPermissaoEscrita();
        Idoso idoso = idosoDAO.buscarPorId(id);
        String nomeIdoso = idoso != null ? idoso.getNome() : "ID " + id;
        idosoDAO.excluir(id);
        logger.info("Idoso excluido: {}", nomeIdoso);
        registrarAuditoria("Excluiu idoso: " + nomeIdoso);
    }

    public List<Idoso> listarTodos() {
        return idosoDAO.listarTodos();
    }

    public Idoso buscarPorId(Long id) {
        return idosoDAO.buscarPorId(id);
    }

    public boolean vincularAoQuarto(Long idosoId, Long quartoId) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
        Idoso idoso = idosoDAO.buscarPorId(idosoId);
        Quarto quarto = quartoDAO.buscarPorId(quartoId);

        if (idoso != null && quarto != null) {
            long ocupacao = idosoDAO.contarPorQuarto(quartoId);
            if (ocupacao < quarto.getCapacidadeMaxima()) {
                idoso.setQuarto(quarto);
                idosoDAO.atualizar(idoso);
                logger.info("Idoso {} vinculado ao quarto {}", idoso.getNome(), quarto.getNumero());
                registrarAuditoria("Vinculou idoso " + idoso.getNome() + " ao quarto " + quarto.getNumero());
                return true;
            }
            logger.warn("Quarto {} está cheio. Capacidade: {}, Ocupação: {}",
                    quarto.getNumero(), quarto.getCapacidadeMaxima(), ocupacao);
        }
        return false;
    }

    public boolean transferirQuarto(Long idosoId, Long novoQuartoId) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
        Idoso idoso = idosoDAO.buscarPorId(idosoId);
        Quarto novoQuarto = quartoDAO.buscarPorId(novoQuartoId);
        if (idoso == null || novoQuarto == null) {
            return false;
        }
        long ocupacao = idosoDAO.contarPorQuarto(novoQuartoId);
        if (ocupacao >= novoQuarto.getCapacidadeMaxima()) {
            logger.warn("Quarto destino {} está cheio. Capacidade: {}, Ocupação: {}",
                    novoQuarto.getNumero(), novoQuarto.getCapacidadeMaxima(), ocupacao);
            return false;
        }
        String quartoAnterior = idoso.getQuarto() != null ? idoso.getQuarto().getNumero() : "nenhum";
        idoso.setQuarto(novoQuarto);
        idosoDAO.atualizar(idoso);
        logger.info("Idoso {} transferido do quarto {} para quarto {}", idoso.getNome(), quartoAnterior, novoQuarto.getNumero());
        registrarAuditoria("Transferiu idoso " + idoso.getNome() + " do quarto " + quartoAnterior + " para quarto " + novoQuarto.getNumero());
        return true;
    }

    public List<Idoso> pesquisarPorNome(String nome) {
        return idosoDAO.buscarPorNome(nome);
    }

    public List<Idoso> listarSemQuarto() {
        return idosoDAO.listarSemQuarto();
    }

    public List<Idoso> listarPorQuarto(Long quartoId) {
        return idosoDAO.buscarPorQuarto(quartoId);
    }

    public void desvincularDoQuarto(Long idosoId) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
        Idoso idoso = idosoDAO.buscarPorId(idosoId);
        if (idoso != null && idoso.getQuarto() != null) {
            String quartoAnterior = idoso.getQuarto().getNumero();
            idoso.setQuarto(null);
            idosoDAO.atualizar(idoso);
            logger.info("Idoso {} desvinculado do quarto {}", idoso.getNome(), quartoAnterior);
            registrarAuditoria("Desvinculou idoso " + idoso.getNome() + " do quarto " + quartoAnterior);
        }
    }

    public void registrarObservacoesGeraisPorEnfermeiro(Long idosoId, String observacoes) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        Idoso idoso = idosoDAO.buscarPorId(idosoId);
        if (idoso == null) {
            throw new IllegalArgumentException("Idoso não encontrado.");
        }
        if (observacoes != null && observacoes.length() > 1000) {
            throw new IllegalArgumentException("As observações devem ter no máximo 1000 caracteres.");
        }

        idoso.setObservacoesGerais(observacoes != null ? observacoes.trim() : null);
        idosoDAO.atualizar(idoso);
        logger.info("Observações gerais registradas por enfermeiro para idoso: {}", idoso.getNome());
        registrarAuditoria("Registrou observações gerais do idoso: " + idoso.getNome());
    }

    public long contarIdosos() {
        return idosoDAO.contarTodos();
    }

    private void validarPermissaoEscrita() {
        validarPermissao(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
    }

    private void validarPermissao(PerfilUsuario... perfisPermitidos) {
        if (!SessionManager.temPerfil(perfisPermitidos)) {
            throw new IllegalStateException("Você não tem permissão para realizar esta operação.");
        }
    }

    private void validarIdosoParaCadastro(Idoso idoso) {
        validarCamposObrigatorios(idoso);
        if (idosoDAO.buscarPorCpf(normalizarCpf(idoso.getCpf())) != null) {
            throw new IllegalArgumentException("Ja existe um idoso cadastrado com este CPF.");
        }
    }

    private void validarIdosoParaAtualizacao(Idoso idoso) {
        validarCamposObrigatorios(idoso);
        Idoso idosoComMesmoCpf = idosoDAO.buscarPorCpf(normalizarCpf(idoso.getCpf()));
        if (idosoComMesmoCpf != null && !idosoComMesmoCpf.getId().equals(idoso.getId())) {
            throw new IllegalArgumentException("Ja existe outro idoso cadastrado com este CPF.");
        }
    }

    private void validarCamposObrigatorios(Idoso idoso) {
        if (idoso == null) {
            throw new IllegalArgumentException("Idoso inválido.");
        }
        if (idoso.getNome() == null || idoso.getNome().trim().length() < 3) {
            throw new IllegalArgumentException("Informe um nome com pelo menos 3 caracteres.");
        }
        if (idoso.getDataNascimento() == null) {
            throw new IllegalArgumentException("Informe a data de nascimento.");
        }
        if (!idoso.getDataNascimento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("A data de nascimento deve estar no passado.");
        }
        if (idoso.getCpf() == null || normalizarCpf(idoso.getCpf()).length() != 11) {
            throw new IllegalArgumentException("Informe um CPF valido com 11 digitos.");
        }
        if (idoso.getObservacoesGerais() != null && idoso.getObservacoesGerais().length() > 1000) {
            throw new IllegalArgumentException("As observações devem ter no máximo 1000 caracteres.");
        }
        validarQuartoSeInformado(idoso.getQuarto());
    }

    private void validarQuartoSeInformado(Quarto quarto) {
        if (quarto == null || quarto.getId() == null) {
            return;
        }

        Quarto quartoPersistido = quartoDAO.buscarPorId(quarto.getId());
        if (quartoPersistido == null) {
            throw new IllegalArgumentException("Quarto selecionado não encontrado.");
        }
        if (!quartoPersistido.isAtivo()) {
            throw new IllegalArgumentException("Selecione um quarto ativo para vincular o idoso.");
        }
    }

    private Idoso prepararIdoso(Idoso origem, Long idExistente) {
        Idoso preparado = new Idoso();
        preparado.setId(idExistente);
        preparado.setNome(origem.getNome().trim());
        preparado.setDataNascimento(origem.getDataNascimento());
        preparado.setCpf(normalizarCpf(origem.getCpf()));
        preparado.setObservacoesGerais(origem.getObservacoesGerais() != null
                ? origem.getObservacoesGerais().trim()
                : null);

        if (origem.getQuarto() != null && origem.getQuarto().getId() != null) {
            preparado.setQuarto(quartoDAO.buscarPorId(origem.getQuarto().getId()));
        } else {
            preparado.setQuarto(null);
        }

        return preparado;
    }

    private String normalizarCpf(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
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
