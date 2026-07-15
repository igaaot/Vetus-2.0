package br.com.vetus.service;

import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.dao.QuartoDAO;
import br.com.vetus.model.Idoso;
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

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Testes do IdosoService")
@ExtendWith(MockitoExtension.class)
class IdosoServiceTest {

    @Mock
    private IdosoDAO idosoDAO;

    @Mock
    private QuartoDAO quartoDAO;

    @Mock
    private AuditoriaService auditoriaService;

    @Mock
    private AtividadeService atividadeService;

    private IdosoService idosoService;

    @BeforeEach
    void setUp() {
        idosoService = new IdosoService(idosoDAO, quartoDAO, auditoriaService, atividadeService);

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
    @DisplayName("Deve cadastrar idoso valido")
    void testCadastrarIdosoValido() {
        Idoso idoso = new Idoso();
        idoso.setNome("Maria da Silva");
        idoso.setCpf("123.456.789-01");
        idoso.setDataNascimento(LocalDate.of(1942, 5, 10));

        when(idosoDAO.buscarPorCpf("12345678901")).thenReturn(null);

        idosoService.cadastrarIdoso(idoso);

        assertEquals("Maria da Silva", idoso.getNome());
        assertEquals("123.456.789-01", idoso.getCpf());
        verify(idosoDAO).salvar(any(Idoso.class));
        verify(atividadeService).sincronizarCotidianoInicial(any());
    }

    @Test
    @DisplayName("Nao deve cadastrar idoso com CPF duplicado")
    void testCadastrarIdosoComCpfDuplicado() {
        Idoso idoso = new Idoso();
        idoso.setNome("Maria da Silva");
        idoso.setCpf("12345678901");
        idoso.setDataNascimento(LocalDate.of(1942, 5, 10));

        when(idosoDAO.buscarPorCpf("12345678901")).thenReturn(new Idoso());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> idosoService.cadastrarIdoso(idoso));

        assertEquals("Ja existe um idoso cadastrado com este CPF.", exception.getMessage());
        verify(idosoDAO, never()).salvar(idoso);
    }

    @Test
    @DisplayName("Deve atualizar idoso mantendo quarto informado")
    void testAtualizarIdoso() {
        Quarto quarto = new Quarto();
        quarto.setId(10L);
        quarto.setNumero("101");
        quarto.setAtivo(true);

        Idoso persistido = new Idoso();
        persistido.setId(1L);
        persistido.setNome("Nome Antigo");
        persistido.setCpf("11122233344");
        persistido.setDataNascimento(LocalDate.of(1940, 1, 1));

        Idoso atualizacao = new Idoso();
        atualizacao.setId(1L);
        atualizacao.setNome("Nome Novo");
        atualizacao.setCpf("55566677788");
        atualizacao.setDataNascimento(LocalDate.of(1939, 2, 2));
        atualizacao.setQuarto(quarto);
        atualizacao.setObservacoesGerais("Precisa de acompanhamento.");

        when(idosoDAO.buscarPorId(1L)).thenReturn(persistido);
        when(quartoDAO.buscarPorId(10L)).thenReturn(quarto);

        idosoService.atualizarIdoso(atualizacao);

        assertEquals("Nome Novo", persistido.getNome());
        assertEquals("55566677788", persistido.getCpf());
        assertEquals(quarto, persistido.getQuarto());
        assertEquals("Precisa de acompanhamento.", persistido.getObservacoesGerais());
        verify(idosoDAO).atualizar(persistido);
    }

    @Test
    @DisplayName("Nao deve atualizar idoso com quarto inativo")
    void testAtualizarIdosoComQuartoInativo() {
        Quarto quarto = new Quarto();
        quarto.setId(10L);
        quarto.setAtivo(false);

        Idoso persistido = new Idoso();
        persistido.setId(1L);

        Idoso atualizacao = new Idoso();
        atualizacao.setId(1L);
        atualizacao.setNome("Nome Novo");
        atualizacao.setCpf("55566677788");
        atualizacao.setDataNascimento(LocalDate.of(1939, 2, 2));
        atualizacao.setQuarto(quarto);

        when(idosoDAO.buscarPorId(1L)).thenReturn(persistido);
        when(quartoDAO.buscarPorId(10L)).thenReturn(quarto);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> idosoService.atualizarIdoso(atualizacao));

        assertEquals("Selecione um quarto ativo para vincular o idoso.", exception.getMessage());
        verify(idosoDAO, never()).atualizar(persistido);
    }

    @Test
    @DisplayName("Deve permitir idoso sem quarto")
    void testCadastrarIdosoSemQuarto() {
        Idoso idoso = new Idoso();
        idoso.setNome("Ana");
        idoso.setCpf("12345678901");
        idoso.setDataNascimento(LocalDate.of(1941, 3, 3));
        idoso.setQuarto(null);

        when(idosoDAO.buscarPorCpf("12345678901")).thenReturn(null);

        idosoService.cadastrarIdoso(idoso);

        assertNull(idoso.getQuarto());
        verify(idosoDAO).salvar(any(Idoso.class));
        verify(atividadeService).sincronizarCotidianoInicial(any());
    }
}
