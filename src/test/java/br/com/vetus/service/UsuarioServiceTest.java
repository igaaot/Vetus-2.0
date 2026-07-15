package br.com.vetus.service;

import br.com.vetus.dao.UsuarioDAO;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Testes do UsuarioService")
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioDAO usuarioDAO;

    @Mock
    private AuditoriaService auditoriaService;

    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        SessionManager.logout();
        usuarioService = new UsuarioService(usuarioDAO, auditoriaService);
    }

    @Test
    @DisplayName("Deve autenticar usuario com credenciais validas")
    void testAutenticarComCredenciaisValidas() {
        String senha = "Admin@2024";
        String hash = BCrypt.hashpw(senha, BCrypt.gensalt(12));

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("admin@vetus.com.br");
        usuario.setSenha(hash);
        usuario.setAtivo(true);

        when(usuarioDAO.buscarPorEmail("admin@vetus.com.br")).thenReturn(usuario);

        Usuario resultado = usuarioService.autenticar("admin@vetus.com.br", senha);

        assertNotNull(resultado);
        assertEquals("admin@vetus.com.br", resultado.getEmail());
        verify(usuarioDAO).buscarPorEmail("admin@vetus.com.br");
    }

    @Test
    @DisplayName("Deve retornar null para credenciais invalidas")
    void testAutenticarComCredenciaisInvalidas() {
        String hash = BCrypt.hashpw("Admin@2024", BCrypt.gensalt(12));

        Usuario usuario = new Usuario();
        usuario.setEmail("admin@vetus.com.br");
        usuario.setSenha(hash);
        usuario.setAtivo(true);

        when(usuarioDAO.buscarPorEmail("admin@vetus.com.br")).thenReturn(usuario);

        Usuario resultado = usuarioService.autenticar("admin@vetus.com.br", "senhaErrada");

        assertNull(resultado);
    }

    @Test
    @DisplayName("Deve retornar null para usuario inativo")
    void testAutenticarUsuarioInativo() {
        String senha = "Admin@2024";
        String hash = BCrypt.hashpw(senha, BCrypt.gensalt(12));

        Usuario usuario = new Usuario();
        usuario.setEmail("admin@vetus.com.br");
        usuario.setSenha(hash);
        usuario.setAtivo(false);

        when(usuarioDAO.buscarPorEmail("admin@vetus.com.br")).thenReturn(usuario);

        Usuario resultado = usuarioService.autenticar("admin@vetus.com.br", senha);

        assertNull(resultado);
    }

    @Test
    @DisplayName("Deve retornar null para usuario nao encontrado")
    void testAutenticarUsuarioNaoEncontrado() {
        when(usuarioDAO.buscarPorEmail("naoexiste@vetus.com.br")).thenReturn(null);

        Usuario resultado = usuarioService.autenticar("naoexiste@vetus.com.br", "qualquerSenha");

        assertNull(resultado);
    }

    @Test
    @DisplayName("Deve cadastrar usuario com senha criptografada")
    void testCadastrarUsuarioComSenhaCriptografada() {
        Usuario usuario = new Usuario();
        usuario.setNome("Teste");
        usuario.setEmail("teste@vetus.com.br");
        usuario.setSenha("Teste@123");
        usuario.setPerfil(PerfilUsuario.ADMINISTRADOR);

        usuarioService.cadastrarUsuario(usuario);

        verify(usuarioDAO).buscarPorEmail("teste@vetus.com.br");
        verify(usuarioDAO).salvar(usuario);
        assertNotEquals("Teste@123", usuario.getSenha());
        assertTrue(BCrypt.checkpw("Teste@123", usuario.getSenha()));
        assertTrue(usuario.isAtivo());
    }

    @Test
    @DisplayName("Nao deve cadastrar usuario com e-mail duplicado")
    void testCadastrarUsuarioComEmailDuplicado() {
        Usuario usuario = new Usuario();
        usuario.setNome("Teste");
        usuario.setEmail("teste@vetus.com.br");
        usuario.setSenha("Teste@123");
        usuario.setPerfil(PerfilUsuario.ADMINISTRADOR);

        when(usuarioDAO.buscarPorEmail("teste@vetus.com.br")).thenReturn(new Usuario());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cadastrarUsuario(usuario));

        assertEquals("Já existe um usuário cadastrado com este e-mail.", exception.getMessage());
        verify(usuarioDAO, never()).salvar(any());
    }

    @Test
    @DisplayName("Deve listar todos os usuarios")
    void testListarTodos() {
        List<Usuario> usuarios = Arrays.asList(new Usuario(), new Usuario());
        when(usuarioDAO.listarTodos()).thenReturn(usuarios);

        List<Usuario> resultado = usuarioService.listarTodos();

        assertEquals(2, resultado.size());
        verify(usuarioDAO).listarTodos();
    }

    @Test
    @DisplayName("Deve desativar usuario existente")
    void testDesativarUsuario() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("teste@vetus.com.br");
        usuario.setAtivo(true);

        when(usuarioDAO.buscarPorId(1L)).thenReturn(usuario);

        usuarioService.desativarUsuario(1L);

        assertFalse(usuario.isAtivo());
        verify(usuarioDAO).atualizar(usuario);
    }

    @Test
    @DisplayName("Deve ativar usuario inativo ao alternar status")
    void testAlternarStatusUsuarioParaAtivo() {
        Usuario usuario = new Usuario();
        usuario.setId(2L);
        usuario.setEmail("inativo@vetus.com.br");
        usuario.setAtivo(false);

        when(usuarioDAO.buscarPorId(2L)).thenReturn(usuario);

        boolean resultado = usuarioService.alternarStatusUsuario(2L);

        assertTrue(resultado);
        assertTrue(usuario.isAtivo());
        verify(usuarioDAO).atualizar(usuario);
    }

    @Test
    @DisplayName("Deve definir permissao para usuario existente")
    void testDefinirPermissao() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("teste@vetus.com.br");
        usuario.setPerfil(PerfilUsuario.RECEPCIONISTA);

        when(usuarioDAO.buscarPorId(1L)).thenReturn(usuario);

        usuarioService.definirPermissao(1L, PerfilUsuario.ADMINISTRADOR);

        assertEquals(PerfilUsuario.ADMINISTRADOR, usuario.getPerfil());
        verify(usuarioDAO).atualizar(usuario);
    }

    @Test
    @DisplayName("Deve atualizar usuario mantendo senha atual quando nao informada")
    void testAtualizarUsuarioSemTrocarSenha() {
        Usuario usuarioPersistido = new Usuario();
        usuarioPersistido.setId(1L);
        usuarioPersistido.setNome("Nome Antigo");
        usuarioPersistido.setEmail("antigo@vetus.com.br");
        usuarioPersistido.setSenha("hash-existente");
        usuarioPersistido.setPerfil(PerfilUsuario.RECEPCIONISTA);
        usuarioPersistido.setAtivo(true);

        Usuario atualizacao = new Usuario();
        atualizacao.setId(1L);
        atualizacao.setNome("Novo Nome");
        atualizacao.setEmail("novo@vetus.com.br");
        atualizacao.setPerfil(PerfilUsuario.ADMINISTRADOR);
        atualizacao.setAtivo(true);

        when(usuarioDAO.buscarPorId(1L)).thenReturn(usuarioPersistido);
        when(usuarioDAO.buscarPorEmail("novo@vetus.com.br")).thenReturn(null);

        usuarioService.atualizarUsuario(atualizacao, null);

        assertEquals("Novo Nome", usuarioPersistido.getNome());
        assertEquals("novo@vetus.com.br", usuarioPersistido.getEmail());
        assertEquals(PerfilUsuario.ADMINISTRADOR, usuarioPersistido.getPerfil());
        assertEquals("hash-existente", usuarioPersistido.getSenha());
        verify(usuarioDAO).atualizar(usuarioPersistido);
    }

    @Test
    @DisplayName("Deve atualizar usuario com nova senha quando informada")
    void testAtualizarUsuarioComNovaSenha() {
        Usuario usuarioPersistido = new Usuario();
        usuarioPersistido.setId(1L);
        usuarioPersistido.setNome("Nome Antigo");
        usuarioPersistido.setEmail("antigo@vetus.com.br");
        usuarioPersistido.setSenha(BCrypt.hashpw("senhaAntiga", BCrypt.gensalt(12)));
        usuarioPersistido.setPerfil(PerfilUsuario.RECEPCIONISTA);
        usuarioPersistido.setAtivo(true);

        Usuario atualizacao = new Usuario();
        atualizacao.setId(1L);
        atualizacao.setNome("Novo Nome");
        atualizacao.setEmail("novo@vetus.com.br");
        atualizacao.setPerfil(PerfilUsuario.ADMINISTRADOR);
        atualizacao.setAtivo(true);

        when(usuarioDAO.buscarPorId(1L)).thenReturn(usuarioPersistido);
        when(usuarioDAO.buscarPorEmail("novo@vetus.com.br")).thenReturn(null);

        usuarioService.atualizarUsuario(atualizacao, "Nova@123");

        assertTrue(BCrypt.checkpw("Nova@123", usuarioPersistido.getSenha()));
        verify(usuarioDAO).atualizar(usuarioPersistido);
    }

    @Test
    @DisplayName("Deve alterar senha do usuario")
    void testAlterarSenha() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("teste@vetus.com.br");
        usuario.setSenha(BCrypt.hashpw("senhaAntiga", BCrypt.gensalt(12)));

        when(usuarioDAO.buscarPorId(1L)).thenReturn(usuario);

        usuarioService.alterarSenha(1L, "novaSenha@123");

        assertTrue(BCrypt.checkpw("novaSenha@123", usuario.getSenha()));
        verify(usuarioDAO).atualizar(usuario);
    }

    @Test
    @DisplayName("Deve retornar aviso temporario para recuperacao de senha")
    void testSolicitarRecuperacaoSenha() {
        String mensagem = usuarioService.solicitarRecuperacaoSenha(" TESTE@VETUS.COM.BR ");

        assertEquals("Se o e-mail estiver cadastrado, solicite ao administrador a redefinicao temporaria da senha.", mensagem);
    }

    @Test
    @DisplayName("Nao deve solicitar recuperacao com e-mail invalido")
    void testSolicitarRecuperacaoSenhaEmailInvalido() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.solicitarRecuperacaoSenha("email-invalido"));

        assertEquals("Informe um e-mail valido.", exception.getMessage());
    }

    @Test
    @DisplayName("Perfis de usuario devem ter valores corretos")
    void testPerfisUsuario() {
        assertEquals(3, PerfilUsuario.values().length);
        assertNotNull(PerfilUsuario.valueOf("ADMINISTRADOR"));
        assertNotNull(PerfilUsuario.valueOf("RECEPCIONISTA"));
        assertNotNull(PerfilUsuario.valueOf("ENFERMEIRO"));
    }

    @Test
    @DisplayName("EqualsAndHashCode deve comparar apenas por ID")
    void testEqualsAndHashCodePorId() {
        Usuario u1 = new Usuario();
        u1.setId(1L);
        u1.setNome("Usuario 1");

        Usuario u2 = new Usuario();
        u2.setId(1L);
        u2.setNome("Usuario 2");

        assertEquals(u1, u2);
        assertEquals(u1.hashCode(), u2.hashCode());
    }

    @Test
    @DisplayName("Usuarios com IDs diferentes devem ser diferentes")
    void testUsuariosComIdsDiferentes() {
        Usuario u1 = new Usuario();
        u1.setId(1L);

        Usuario u2 = new Usuario();
        u2.setId(2L);

        assertNotEquals(u1, u2);
    }
}
