package br.com.vetus.service;

import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.dao.QuartoDAO;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Testes do QuartoService")
@ExtendWith(MockitoExtension.class)
class QuartoServiceTest {

    @Mock
    private QuartoDAO quartoDAO;

    @Mock
    private IdosoDAO idosoDAO;

    @Mock
    private AuditoriaService auditoriaService;

    private QuartoService quartoService;

    @BeforeEach
    void setUp() {
        quartoService = new QuartoService(quartoDAO, idosoDAO, auditoriaService);

        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setNome("Admin");
        admin.setPerfil(PerfilUsuario.ADMINISTRADOR);
        SessionManager.setUsuarioLogado(admin);
    }

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Deve cadastrar quarto novo e ativar por padrao")
    void deveCadastrarQuartoNovoEAtivarPorPadrao() {
        Quarto quarto = new Quarto();
        quarto.setNumero("101");
        quarto.setCapacidadeMaxima(2);
        quarto.setAtivo(false);

        when(quartoDAO.buscarPorNumero("101")).thenReturn(null);

        quartoService.cadastrarQuarto(quarto);

        assertTrue(quarto.isAtivo());
        verify(quartoDAO).salvar(quarto);
    }

    @Test
    @DisplayName("Nao deve cadastrar quarto com numero duplicado")
    void naoDeveCadastrarQuartoComNumeroDuplicado() {
        Quarto existente = new Quarto();
        existente.setId(10L);
        existente.setNumero("101");

        Quarto novo = new Quarto();
        novo.setNumero("101");
        novo.setCapacidadeMaxima(2);

        when(quartoDAO.buscarPorNumero("101")).thenReturn(existente);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> quartoService.cadastrarQuarto(novo));

        assertEquals("Já existe um quarto com o número: 101", ex.getMessage());
        verify(quartoDAO, never()).salvar(novo);
    }
}
