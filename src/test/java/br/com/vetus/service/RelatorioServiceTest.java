package br.com.vetus.service;

import br.com.vetus.model.Atividade;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Testes do RelatorioService")
class RelatorioServiceTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Deve gerar e exportar relatorio de medicamentos")
    void testGerarExportarRelatorioMedicamentos() throws Exception {
        SessionManager.setUsuarioLogado(criarUsuario("Admin", PerfilUsuario.ADMINISTRADOR));
        MedicamentoService medicamentoService = mock(MedicamentoService.class);
        RelatorioService service = criarServiceComMedicamento(medicamentoService);
        when(medicamentoService.listarTodos()).thenReturn(List.of(criarMedicamento(criarIdoso(1L, "Maria"))));

        String relatorio = service.gerarRelatorioMedicamentos();
        Path destino = tempDir.resolve("medicamentos.pdf");
        service.exportarRelatorioMedicamentos(destino);
        String pdf = Files.readString(destino, StandardCharsets.ISO_8859_1);

        assertTrue(relatorio.contains("RELATORIO DE MEDICAMENTOS"));
        assertTrue(relatorio.contains("Losartana"));
        assertTrue(relatorio.contains("Maria"));
        assertTrue(pdf.startsWith("%PDF-"));
        assertTrue(pdf.contains("RELATORIO DE MEDICAMENTOS"));
        assertTrue(pdf.contains("Dosagem: 50mg"));
    }

    @Test
    @DisplayName("Deve gerar relatorio geral com quartos, capacidade, ocupacao e idosos")
    void testGerarRelatorioGeralInstituicao() {
        SessionManager.setUsuarioLogado(criarUsuario("Admin", PerfilUsuario.ADMINISTRADOR));
        QuartoService quartoService = mock(QuartoService.class);
        IdosoService idosoService = mock(IdosoService.class);
        RelatorioService service = new RelatorioService(
                quartoService, idosoService, mock(MedicamentoService.class), mock(AtividadeService.class), mock(OcorrenciaService.class));

        Quarto quarto = new Quarto();
        quarto.setId(10L);
        quarto.setNumero("101");
        quarto.setCapacidadeMaxima(2);
        quarto.setAtivo(true);

        Idoso idoso = criarIdoso(1L, "Maria");
        idoso.setQuarto(quarto);
        when(quartoService.listarTodos()).thenReturn(List.of(quarto));
        when(quartoService.listarIdososPorQuarto(10L)).thenReturn(List.of(idoso));
        when(idosoService.listarTodos()).thenReturn(List.of(idoso));

        String relatorio = service.gerarRelatorioGeralInstituicao();

        assertTrue(relatorio.contains("RELATORIO GERAL DA INSTITUICAO"));
        assertTrue(relatorio.contains("Quarto 101 | Capacidade: 2 | Idosos vinculados: 1"));
        assertTrue(relatorio.contains("- Maria | CPF: 123.456.789-01"));
        assertTrue(relatorio.contains("Total de idosos: 1"));
    }

    @Test
    @DisplayName("Deve gerar e exportar agenda diaria do idoso")
    void testExportarAgendaDiariaIdoso() throws Exception {
        SessionManager.setUsuarioLogado(criarUsuarioEnfermeiro());
        QuartoService quartoService = mock(QuartoService.class);
        IdosoService idosoService = mock(IdosoService.class);
        MedicamentoService medicamentoService = mock(MedicamentoService.class);
        AtividadeService atividadeService = mock(AtividadeService.class);
        OcorrenciaService ocorrenciaService = mock(OcorrenciaService.class);
        RelatorioService service = new RelatorioService(
                quartoService, idosoService, medicamentoService, atividadeService, ocorrenciaService);

        Idoso idoso = criarIdoso(1L, "Maria");
        when(idosoService.buscarPorId(1L)).thenReturn(idoso);
        when(medicamentoService.listarPorIdoso(1L)).thenReturn(List.of(criarMedicamento(idoso)));
        when(atividadeService.listarPorData(LocalDate.now())).thenReturn(List.of(criarAtividade(idoso)));
        when(ocorrenciaService.listarPorData(LocalDate.now())).thenReturn(List.of(criarOcorrencia(idoso)));

        String agenda = service.exportarAgendaDiariaIdoso(1L);
        Path destino = tempDir.resolve("agenda-maria.pdf");
        service.exportarAgendaDiariaIdoso(1L, destino);
        String pdf = Files.readString(destino, StandardCharsets.ISO_8859_1);

        assertTrue(agenda.contains("AGENDA DIARIA DO IDOSO"));
        assertTrue(agenda.contains("Losartana"));
        assertTrue(agenda.contains("Cafe da manha"));
        assertTrue(agenda.contains("Queda sem lesao aparente"));
        assertTrue(pdf.startsWith("%PDF-"));
        assertTrue(pdf.contains("Responsavel: Enfermeira Ana"));
    }

    @Test
    @DisplayName("Deve informar quando idoso nao for encontrado na agenda")
    void testAgendaIdosoNaoEncontrado() {
        SessionManager.setUsuarioLogado(criarUsuarioEnfermeiro());
        IdosoService idosoService = mock(IdosoService.class);
        RelatorioService service = new RelatorioService(
                mock(QuartoService.class), idosoService, mock(MedicamentoService.class), mock(AtividadeService.class), mock(OcorrenciaService.class));
        when(idosoService.buscarPorId(99L)).thenReturn(null);

        assertEquals("Idoso nao encontrado.", service.exportarAgendaDiariaIdoso(99L));
    }

    private RelatorioService criarServiceComMedicamento(MedicamentoService medicamentoService) {
        return new RelatorioService(
                mock(QuartoService.class), mock(IdosoService.class), medicamentoService,
                mock(AtividadeService.class), mock(OcorrenciaService.class));
    }

    private Idoso criarIdoso(Long id, String nome) {
        Idoso idoso = new Idoso();
        idoso.setId(id);
        idoso.setNome(nome);
        idoso.setCpf("12345678901");
        return idoso;
    }

    private Medicamento criarMedicamento(Idoso idoso) {
        Medicamento medicamento = new Medicamento();
        medicamento.setIdoso(idoso);
        medicamento.setNome("Losartana");
        medicamento.setDosagem("50mg");
        medicamento.setHorarioPrescrito(LocalTime.of(8, 0));
        medicamento.setObservacoes("Apos cafe");
        return medicamento;
    }

    private Atividade criarAtividade(Idoso idoso) {
        Atividade atividade = new Atividade();
        atividade.setIdoso(idoso);
        atividade.setHorario(LocalTime.of(7, 30));
        atividade.setDescricao("Cafe da manha");
        atividade.setRealizada(false);
        return atividade;
    }

    private Ocorrencia criarOcorrencia(Idoso idoso) {
        Usuario usuario = criarUsuarioEnfermeiro();
        Ocorrencia ocorrencia = new Ocorrencia();
        ocorrencia.setIdoso(idoso);
        ocorrencia.setData(LocalDateTime.of(2026, 4, 6, 9, 0));
        ocorrencia.setDescricao("Queda sem lesao aparente");
        ocorrencia.setResponsavel(usuario);
        return ocorrencia;
    }

    private Usuario criarUsuarioEnfermeiro() {
        return criarUsuario("Enfermeira Ana", PerfilUsuario.ENFERMEIRO);
    }

    private Usuario criarUsuario(String nome, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome(nome);
        usuario.setPerfil(perfil);
        return usuario;
    }
}
