package br.com.vetus.service;

import br.com.vetus.dao.FamiliarDAO;
import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.model.Familiar;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Testes do FamiliarService")
@ExtendWith(MockitoExtension.class)
class FamiliarServiceTest {

    @Mock
    private FamiliarDAO familiarDAO;

    @Mock
    private IdosoDAO idosoDAO;

    @Mock
    private AuditoriaService auditoriaService;

    private FamiliarService familiarService;

    @BeforeEach
    void setUp() {
        familiarService = new FamiliarService(familiarDAO, idosoDAO, auditoriaService);

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Recepcao");
        usuario.setPerfil(PerfilUsuario.RECEPCIONISTA);
        SessionManager.setUsuarioLogado(usuario);
    }

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Deve cadastrar familiar valido")
    void testCadastrarFamiliarValido() {
        Idoso idoso = new Idoso();
        idoso.setId(10L);
        idoso.setNome("Maria");

        Familiar familiar = new Familiar();
        familiar.setNome("Ana");
        familiar.setTelefone("(11) 99999-0000");
        familiar.setEmail("ana@email.com");
        familiar.setParentesco("Filha");
        familiar.setIdoso(idoso);

        when(idosoDAO.buscarPorId(10L)).thenReturn(idoso);

        familiarService.cadastrarFamiliar(familiar);

        verify(familiarDAO).salvar(familiar);
    }

    @Test
    @DisplayName("Nao deve cadastrar familiar sem idoso valido")
    void testCadastrarFamiliarSemIdosoValido() {
        Idoso idoso = new Idoso();
        idoso.setId(10L);

        Familiar familiar = new Familiar();
        familiar.setNome("Ana");
        familiar.setTelefone("(11) 99999-0000");
        familiar.setEmail("ana@email.com");
        familiar.setParentesco("Filha");
        familiar.setIdoso(idoso);

        when(idosoDAO.buscarPorId(10L)).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> familiarService.cadastrarFamiliar(familiar));

        assertEquals("Idoso vinculado não encontrado no sistema.", exception.getMessage());
        verify(familiarDAO, never()).salvar(familiar);
    }

    @Test
    @DisplayName("Nao deve permitir cadastro sem permissao")
    void testCadastrarFamiliarSemPermissao() {
        SessionManager.logout();
        Usuario usuario = new Usuario();
        usuario.setPerfil(PerfilUsuario.ADMINISTRADOR);
        SessionManager.setUsuarioLogado(usuario);

        Familiar familiar = new Familiar();
        familiar.setNome("Ana");
        familiar.setTelefone("(11) 99999-0000");
        familiar.setEmail("ana@email.com");
        familiar.setParentesco("Filha");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> familiarService.cadastrarFamiliar(familiar));

        assertEquals("Acesso negado. Apenas recepcionistas podem cadastrar, editar ou excluir familiares.",
                exception.getMessage());
        verify(familiarDAO, never()).salvar(familiar);
    }

    @Test
    @DisplayName("Deve atualizar familiar valido")
    void testAtualizarFamiliarValido() {
        Idoso idoso = new Idoso();
        idoso.setId(10L);
        idoso.setNome("Maria");

        Familiar familiar = new Familiar();
        familiar.setId(1L);
        familiar.setNome("Ana");
        familiar.setTelefone("(11) 99999-0000");
        familiar.setEmail("ana@email.com");
        familiar.setParentesco("Filha");
        familiar.setIdoso(idoso);

        when(idosoDAO.buscarPorId(10L)).thenReturn(idoso);

        familiarService.atualizarFamiliar(familiar);

        verify(familiarDAO).atualizar(familiar);
    }
}
