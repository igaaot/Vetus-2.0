package br.com.vetus.service;

import br.com.vetus.dao.OcorrenciaDAO;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Testes do OcorrenciaService")
@ExtendWith(MockitoExtension.class)
class OcorrenciaServiceTest {

    @Mock
    private OcorrenciaDAO ocorrenciaDAO;

    private OcorrenciaService ocorrenciaService;
    private final LocalDateTime agora = LocalDateTime.of(2026, 4, 6, 9, 30);

    @BeforeEach
    void setUp() {
        ocorrenciaService = new OcorrenciaService(ocorrenciaDAO, () -> agora);
    }

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Enfermeiro deve registrar ocorrencia com data automatica e responsavel")
    void testRegistrarOcorrencia() {
        SessionManager.setUsuarioLogado(criarUsuario("Enfermeira Ana", PerfilUsuario.ENFERMEIRO));
        Ocorrencia ocorrencia = criarOcorrenciaBase();

        ocorrenciaService.registrarOcorrencia(ocorrencia);

        ArgumentCaptor<Ocorrencia> captor = ArgumentCaptor.forClass(Ocorrencia.class);
        verify(ocorrenciaDAO).salvar(captor.capture());
        assertEquals(agora, captor.getValue().getData());
        assertEquals("Enfermeira Ana", captor.getValue().getResponsavel().getNome());
        assertEquals("Queda sem lesao aparente", captor.getValue().getDescricao());
    }

    @Test
    @DisplayName("Nao deve permitir registro por perfil sem permissao")
    void testNaoPermiteRegistroSemPermissao() {
        SessionManager.setUsuarioLogado(criarUsuario("Recepcao", PerfilUsuario.RECEPCIONISTA));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ocorrenciaService.registrarOcorrencia(criarOcorrenciaBase()));

        assertEquals("Apenas enfermeiros podem registrar ocorrencias.", ex.getMessage());
        verify(ocorrenciaDAO, never()).salvar(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Administrador deve consultar historico por idoso")
    void testAdministradorConsultaHistoricoPorIdoso() {
        SessionManager.setUsuarioLogado(criarUsuario("Admin", PerfilUsuario.ADMINISTRADOR));
        when(ocorrenciaDAO.listarPorIdoso(1L)).thenReturn(List.of(new Ocorrencia()));

        List<Ocorrencia> resultado = ocorrenciaService.listarHistoricoPorIdoso(1L);

        assertEquals(1, resultado.size());
        verify(ocorrenciaDAO).listarPorIdoso(1L);
    }

    @Test
    @DisplayName("Enfermeiro deve consultar ocorrencias recentes")
    void testEnfermeiroConsultaRecentes() {
        SessionManager.setUsuarioLogado(criarUsuario("Enfermeira Ana", PerfilUsuario.ENFERMEIRO));
        when(ocorrenciaDAO.listarRecentes(10)).thenReturn(List.of(new Ocorrencia(), new Ocorrencia()));

        List<Ocorrencia> resultado = ocorrenciaService.listarRecentes(10);

        assertEquals(2, resultado.size());
        verify(ocorrenciaDAO).listarRecentes(10);
    }

    @Test
    @DisplayName("Nao deve permitir consulta por perfil sem permissao")
    void testNaoPermiteConsultaSemPermissao() {
        SessionManager.setUsuarioLogado(criarUsuario("Recepcao", PerfilUsuario.RECEPCIONISTA));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ocorrenciaService.listarTodas());

        assertEquals("Apenas enfermeiros e administradores podem consultar ocorrencias.", ex.getMessage());
        verify(ocorrenciaDAO, never()).listarTodos();
    }

    private Ocorrencia criarOcorrenciaBase() {
        Idoso idoso = new Idoso();
        idoso.setId(1L);
        idoso.setNome("Maria");

        Ocorrencia ocorrencia = new Ocorrencia();
        ocorrencia.setIdoso(idoso);
        ocorrencia.setDescricao("Queda sem lesao aparente");
        return ocorrencia;
    }

    private Usuario criarUsuario(String nome, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setPerfil(perfil);
        return usuario;
    }
}
