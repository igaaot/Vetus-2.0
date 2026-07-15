package br.com.vetus.service;

import br.com.vetus.dao.AtividadeDAO;
import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.model.Atividade;
import br.com.vetus.model.Idoso;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Testes do AtividadeService")
@ExtendWith(MockitoExtension.class)
class AtividadeServiceTest {

    @Mock
    private AtividadeDAO atividadeDAO;

    @Mock
    private IdosoDAO idosoDAO;

    @Mock
    private AuditoriaService auditoriaService;

    private AtividadeService atividadeService;
    private final LocalDate hoje = LocalDate.of(2026, 4, 5);

    @BeforeEach
    void setUp() {
        atividadeService = new AtividadeService(atividadeDAO, idosoDAO, () -> hoje, auditoriaService);
    }

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Deve cadastrar cotidiano padrao com flags corretas")
    void testCadastrarCotidianoPadrao() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Atividade atividade = criarPadrao("Cafe da manha", LocalTime.of(8, 0));

        atividadeService.cadastrarCotidianoPadrao(atividade);

        ArgumentCaptor<Atividade> captor = ArgumentCaptor.forClass(Atividade.class);
        verify(atividadeDAO).salvar(captor.capture());
        assertTrue(captor.getValue().isPadrao());
        assertFalse(captor.getValue().isRealizada());
        assertEquals(null, captor.getValue().getDataReferencia());
    }

    @Test
    @DisplayName("Deve gerar cotidiano diario sem duplicar atividades existentes")
    void testListarPorDataGeraSemDuplicar() {
        Atividade padrao = criarPadrao("Banho assistido", LocalTime.of(9, 0));
        Atividade atividadeHoje = criarAtividadeDia(1L, "Banho assistido", LocalTime.of(9, 0), false, hoje);
        Idoso idoso = new Idoso();
        idoso.setId(1L);
        idoso.setNome("Maria");

        when(idosoDAO.listarTodos()).thenReturn(List.of(idoso));
        when(atividadeDAO.listarPadroesPorIdoso(1L)).thenReturn(List.of(padrao));
        when(atividadeDAO.listarPorDataEIdoso(hoje, 1L)).thenReturn(List.of(atividadeHoje), List.of(atividadeHoje));
        when(atividadeDAO.listarPorData(hoje)).thenReturn(List.of(atividadeHoje));

        List<Atividade> resultado = atividadeService.listarPorData(hoje);

        assertEquals(1, resultado.size());
        verify(atividadeDAO, never()).salvar(any());
    }

    @Test
    @DisplayName("Deve criar rotina do dia a partir do padrao")
    void testGerarCotidianoDiario() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Atividade padrao = criarPadrao("Lanche da tarde", LocalTime.of(15, 0));
        when(atividadeDAO.listarPorDataEIdoso(hoje, 1L)).thenReturn(List.of());

        atividadeService.gerarCotidianoDiario(1L, List.of(padrao));

        ArgumentCaptor<Atividade> captor = ArgumentCaptor.forClass(Atividade.class);
        verify(atividadeDAO).salvar(captor.capture());
        assertFalse(captor.getValue().isPadrao());
        assertEquals(hoje, captor.getValue().getDataReferencia());
        assertEquals("Lanche da tarde", captor.getValue().getDescricao());
    }

    @Test
    @DisplayName("Deve marcar atividade do dia como realizada")
    void testMarcarAtividadeRealizada() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Atividade atividade = criarAtividadeDia(1L, "Fisioterapia", LocalTime.of(10, 0), false, hoje);
        atividade.setId(10L);
        when(atividadeDAO.buscarPorId(10L)).thenReturn(atividade);

        atividadeService.marcarAtividadeRealizada(10L);

        assertTrue(atividade.isRealizada());
        assertEquals("Usuario Teste", atividade.getResponsavel().getNome());
        verify(atividadeDAO).atualizar(atividade);
    }

    @Test
    @DisplayName("Deve marcar atividade do dia como pendente")
    void testMarcarAtividadePendente() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Atividade atividade = criarAtividadeDia(1L, "Fisioterapia", LocalTime.of(10, 0), true, hoje);
        atividade.setId(10L);
        atividade.setResponsavel(criarUsuario("Responsavel Anterior", PerfilUsuario.ENFERMEIRO));
        when(atividadeDAO.buscarPorId(10L)).thenReturn(atividade);

        atividadeService.marcarAtividadePendente(10L);

        assertFalse(atividade.isRealizada());
        assertEquals(null, atividade.getResponsavel());
        verify(atividadeDAO).atualizar(atividade);
    }

    @Test
    @DisplayName("Deve ajustar apenas atividade do dia atual")
    void testAjustarAtividadeSomenteNoDiaAtual() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Atividade persistida = criarAtividadeDia(1L, "Passeio", LocalTime.of(16, 0), false, hoje);
        persistida.setId(15L);
        when(atividadeDAO.buscarPorId(15L)).thenReturn(persistida);

        Atividade ajuste = new Atividade();
        ajuste.setId(15L);
        ajuste.setDescricao("Passeio no jardim");
        ajuste.setHorario(LocalTime.of(16, 30));

        atividadeService.ajustarAtividadeSomenteNoDiaAtual(ajuste);

        assertEquals("Passeio no jardim", persistida.getDescricao());
        assertEquals(LocalTime.of(16, 30), persistida.getHorario());
        verify(atividadeDAO).atualizar(persistida);
    }

    @Test
    @DisplayName("Nao deve permitir ajuste em atividade fora do dia atual")
    void testNaoPermiteAjusteForaDoDiaAtual() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Atividade persistida = criarAtividadeDia(1L, "Passeio", LocalTime.of(16, 0), false, hoje.minusDays(1));
        persistida.setId(15L);
        when(atividadeDAO.buscarPorId(15L)).thenReturn(persistida);

        Atividade ajuste = new Atividade();
        ajuste.setId(15L);
        ajuste.setDescricao("Passeio no jardim");
        ajuste.setHorario(LocalTime.of(16, 30));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> atividadeService.ajustarAtividadeSomenteNoDiaAtual(ajuste));

        assertEquals("Somente atividades do dia atual podem ser alteradas.", ex.getMessage());
        verify(atividadeDAO, never()).atualizar(any());
    }

    @Test
    @DisplayName("Deve listar historico de atividades")
    void testListarHistorico() {
        when(atividadeDAO.listarHistorico()).thenReturn(List.of(new Atividade(), new Atividade()));

        List<Atividade> historico = atividadeService.listarHistorico();

        assertEquals(2, historico.size());
        verify(atividadeDAO).listarHistorico();
    }

    @Test
    @DisplayName("Nao deve permitir horario fora da faixa do cotidiano")
    void testNaoPermiteAtualizarPadraoForaDaFaixa() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Atividade padrao = criarPadrao("Cafe da manha", LocalTime.of(8, 0));
        padrao.setId(22L);
        padrao.setCodigoPadrao("slot-0800-cafe");
        padrao.setHorarioMinimo(LocalTime.of(7, 30));
        padrao.setHorarioMaximo(LocalTime.of(8, 30));

        when(atividadeDAO.buscarPorId(22L)).thenReturn(padrao);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> atividadeService.atualizarCotidianoPadrao(22L, 1L, true, "Cafe reforcado", LocalTime.of(9, 0)));

        assertEquals("O horario deve permanecer entre 07:30 e 08:30.", ex.getMessage());
        verify(atividadeDAO, never()).salvar(any());
        verify(atividadeDAO, never()).atualizar(any());
    }

    @Test
    @DisplayName("Nao deve gerar atividades automaticamente ao consultar data passada")
    void testNaoGeraAtividadesAutomaticamenteParaDataPassada() {
        LocalDate ontem = hoje.minusDays(1);
        when(atividadeDAO.listarPorData(ontem)).thenReturn(List.of());

        List<Atividade> resultado = atividadeService.listarPorData(ontem);

        assertTrue(resultado.isEmpty());
        verify(atividadeDAO, never()).listarPadroes();
        verify(atividadeDAO, never()).salvar(any());
    }

    private Atividade criarPadrao(String descricao, LocalTime horario) {
        Idoso idoso = new Idoso();
        idoso.setId(1L);
        idoso.setNome("Maria");

        Atividade atividade = new Atividade();
        atividade.setDescricao(descricao);
        atividade.setHorario(horario);
        atividade.setIdoso(idoso);
        atividade.setPadrao(true);
        return atividade;
    }

    private Atividade criarAtividadeDia(Long idosoId, String descricao, LocalTime horario, boolean realizada, LocalDate data) {
        Idoso idoso = new Idoso();
        idoso.setId(idosoId);
        idoso.setNome("Maria");

        Atividade atividade = new Atividade();
        atividade.setDescricao(descricao);
        atividade.setHorario(horario);
        atividade.setIdoso(idoso);
        atividade.setPadrao(false);
        atividade.setRealizada(realizada);
        atividade.setDataReferencia(data);
        return atividade;
    }

    private void logarComo(PerfilUsuario perfil) {
        SessionManager.setUsuarioLogado(criarUsuario("Usuario Teste", perfil));
    }

    private Usuario criarUsuario(String nome, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome(nome);
        usuario.setPerfil(perfil);
        return usuario;
    }
}
