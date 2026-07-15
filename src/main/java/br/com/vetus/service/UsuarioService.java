package br.com.vetus.service;

import br.com.vetus.dao.UsuarioDAO;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class UsuarioService {
    private static final Logger logger = LoggerFactory.getLogger(UsuarioService.class);
    private final UsuarioDAO usuarioDAO;
    private final AuditoriaService auditoriaService;

    public UsuarioService() {
        this(new UsuarioDAO(), new AuditoriaService());
    }

    public UsuarioService(UsuarioDAO usuarioDAO) {
        this(usuarioDAO, new AuditoriaService());
    }

    public UsuarioService(UsuarioDAO usuarioDAO, AuditoriaService auditoriaService) {
        this.usuarioDAO = usuarioDAO;
        this.auditoriaService = auditoriaService;
    }

    public Usuario autenticar(String email, String senha) {
        try {
            Usuario usuario = usuarioDAO.buscarPorEmail(email);
            if (usuario != null && usuario.isAtivo() && BCrypt.checkpw(senha, usuario.getSenha())) {
                logger.info("Usu\u00e1rio autenticado com sucesso: {}", email);
                registrarAuditoria(usuario, "Login realizado com sucesso: " + email);
                return usuario;
            }
        } catch (Exception e) {
            logger.error("Erro ao autenticar usu\u00e1rio: {}", email, e);
        }
        logger.warn("Tentativa de login inv\u00e1lida para: {}", email);
        return null;
    }

    public void cadastrarUsuario(Usuario usuario) {
        validarUsuarioParaCadastro(usuario);

        Usuario existente = usuarioDAO.buscarPorEmail(normalizarEmail(usuario.getEmail()));
        if (existente != null) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com este e-mail.");
        }

        String senhaHash = BCrypt.hashpw(usuario.getSenha(), BCrypt.gensalt(12));
        usuario.setNome(usuario.getNome().trim());
        usuario.setEmail(normalizarEmail(usuario.getEmail()));
        usuario.setSenha(senhaHash);
        usuario.setAtivo(true);
        usuarioDAO.salvar(usuario);
        logger.info("Usu\u00e1rio cadastrado: {}", usuario.getEmail());
        registrarAuditoria("Cadastrou usu\u00e1rio: " + usuario.getEmail());
    }

    public List<Usuario> listarTodos() {
        return usuarioDAO.listarTodos();
    }

    public void atualizarUsuario(Usuario usuario) {
        atualizarUsuario(usuario, null);
    }

    public void atualizarUsuario(Usuario usuario, String novaSenha) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Usuário inválido para atualização.");
        }

        Usuario usuarioPersistido = usuarioDAO.buscarPorId(usuario.getId());
        if (usuarioPersistido == null) {
            throw new IllegalArgumentException("Usuário não encontrado.");
        }

        validarUsuarioParaAtualizacao(usuario);

        Usuario usuarioComMesmoEmail = usuarioDAO.buscarPorEmail(normalizarEmail(usuario.getEmail()));
        if (usuarioComMesmoEmail != null && !usuarioComMesmoEmail.getId().equals(usuario.getId())) {
            throw new IllegalArgumentException("Já existe outro usuário cadastrado com este e-mail.");
        }

        usuarioPersistido.setNome(usuario.getNome().trim());
        usuarioPersistido.setEmail(normalizarEmail(usuario.getEmail()));
        usuarioPersistido.setPerfil(usuario.getPerfil());
        usuarioPersistido.setAtivo(usuario.isAtivo());

        if (novaSenha != null && !novaSenha.isBlank()) {
            validarSenha(novaSenha);
            usuarioPersistido.setSenha(BCrypt.hashpw(novaSenha, BCrypt.gensalt(12)));
        }

        usuarioDAO.atualizar(usuarioPersistido);
        logger.info("Usu\u00e1rio atualizado: {}", usuarioPersistido.getEmail());
        registrarAuditoria("Editou usu\u00e1rio: " + usuarioPersistido.getEmail());
    }

    public void desativarUsuario(Long usuarioId) {
        Usuario usuario = usuarioDAO.buscarPorId(usuarioId);
        if (usuario != null) {
            Usuario usuarioLogado = SessionManager.getUsuarioLogado();
            if (usuarioLogado != null && usuarioId.equals(usuarioLogado.getId())) {
                throw new IllegalArgumentException("Você não pode desativar o próprio usuário logado.");
            }
            if (!usuario.isAtivo()) {
                throw new IllegalArgumentException("O usuário selecionado já está desativado.");
            }

            usuario.setAtivo(false);
            usuarioDAO.atualizar(usuario);
            logger.info("Usu\u00e1rio desativado: {}", usuario.getEmail());
            registrarAuditoria("Desativou usu\u00e1rio: " + usuario.getEmail());
        }
    }

    public boolean alternarStatusUsuario(Long usuarioId) {
        Usuario usuario = usuarioDAO.buscarPorId(usuarioId);
        if (usuario == null) {
            throw new IllegalArgumentException("Usu\u00e1rio n\u00e3o encontrado.");
        }

        Usuario usuarioLogado = SessionManager.getUsuarioLogado();
        if (usuarioLogado != null && usuarioId.equals(usuarioLogado.getId()) && usuario.isAtivo()) {
            throw new IllegalArgumentException("Voc\u00ea n\u00e3o pode desativar o pr\u00f3prio usu\u00e1rio logado.");
        }

        boolean novoStatus = !usuario.isAtivo();
        usuario.setAtivo(novoStatus);
        usuarioDAO.atualizar(usuario);

        String acao = novoStatus ? "Ativou usu\u00e1rio: " : "Desativou usu\u00e1rio: ";
        logger.info("Usu\u00e1rio {}: {}", novoStatus ? "ativado" : "desativado", usuario.getEmail());
        registrarAuditoria(acao + usuario.getEmail());
        return novoStatus;
    }

    public void definirPermissao(Long usuarioId, PerfilUsuario perfil) {
        Usuario usuario = usuarioDAO.buscarPorId(usuarioId);
        if (usuario != null) {
            usuario.setPerfil(perfil);
            usuarioDAO.atualizar(usuario);
            logger.info("Perfil do usu\u00e1rio {} alterado para {}", usuario.getEmail(), perfil);
            registrarAuditoria("Alterou perfil do usu\u00e1rio " + usuario.getEmail() + " para " + perfil);
        }
    }

    public void alterarSenha(Long usuarioId, String novaSenha) {
        Usuario usuario = usuarioDAO.buscarPorId(usuarioId);
        if (usuario != null) {
            validarSenha(novaSenha);
            String senhaHash = BCrypt.hashpw(novaSenha, BCrypt.gensalt(12));
            usuario.setSenha(senhaHash);
            usuarioDAO.atualizar(usuario);
            logger.info("Senha alterada para usu\u00e1rio: {}", usuario.getEmail());
            registrarAuditoria("Alterou senha do usu\u00e1rio: " + usuario.getEmail());
        }
    }

    public String solicitarRecuperacaoSenha(String email) {
        if (email == null || normalizarEmail(email).isBlank()) {
            throw new IllegalArgumentException("Informe o e-mail cadastrado para recuperar a senha.");
        }
        String emailNormalizado = normalizarEmail(email);
        if (!emailNormalizado.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Informe um e-mail valido.");
        }

        logger.info("Solicitação de recuperação de senha para: {}", emailNormalizado);
        return "Se o e-mail estiver cadastrado, solicite ao administrador a redefinicao temporaria da senha.";
    }

    private void validarUsuarioParaCadastro(Usuario usuario) {
        validarCamposObrigatorios(usuario);
        validarSenha(usuario != null ? usuario.getSenha() : null);
    }

    private void validarUsuarioParaAtualizacao(Usuario usuario) {
        validarCamposObrigatorios(usuario);
    }

    private void validarCamposObrigatorios(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("Usuário inválido.");
        }
        if (usuario.getNome() == null || usuario.getNome().trim().length() < 3) {
            throw new IllegalArgumentException("Informe um nome com pelo menos 3 caracteres.");
        }
        if (usuario.getEmail() == null || usuario.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("O e-mail e obrigatorio.");
        }
        if (!normalizarEmail(usuario.getEmail()).matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Informe um e-mail valido.");
        }
        if (usuario.getPerfil() == null) {
            throw new IllegalArgumentException("Selecione um perfil para o usuário.");
        }
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("A senha e obrigatoria.");
        }
        if (senha.length() < 6) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 6 caracteres.");
        }
    }

    private String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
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

    private void registrarAuditoria(Usuario usuario, String acao) {
        try {
            auditoriaService.registrarAcao(usuario, acao);
        } catch (Exception e) {
            logger.warn("Erro ao registrar auditoria: {}", e.getMessage());
        }
    }
}
