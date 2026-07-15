package br.com.vetus.service;

import br.com.vetus.dao.MedicamentoDAO;
import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.StatusMedicamento;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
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

@DisplayName("Testes do MedicamentoService")
@ExtendWith(MockitoExtension.class)
class MedicamentoServiceTest {

    @Mock
    private MedicamentoDAO medicamentoDAO;

    @Mock
    private AuditoriaService auditoriaService;

    private MedicamentoService medicamentoService;
    private final LocalDateTime agoraFixo = LocalDateTime.of(2026, 4, 5, 9, 15);

    @BeforeEach
    void setUp() {
        medicamentoService = new MedicamentoService(medicamentoDAO, () -> agoraFixo, auditoriaService);
    }

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Deve detectar atraso quando horario real excede 30 minutos")
    void testVerificarAtrasoComMaisde30Minutos() {
        Medicamento med = new Medicamento();
        med.setNome("Paracetamol");
        med.setHorarioPrescrito(LocalTime.of(8, 0));

        LocalTime horarioReal = LocalTime.of(8, 45);

        assertTrue(medicamentoService.verificarAtraso(med, horarioReal));
    }

    @Test
    @DisplayName("Nao deve detectar atraso quando horario real esta dentro de 30 minutos")
    void testVerificarSemAtraso() {
        Medicamento med = new Medicamento();
        med.setNome("Paracetamol");
        med.setHorarioPrescrito(LocalTime.of(8, 0));

        LocalTime horarioReal = LocalTime.of(8, 20);

        assertFalse(medicamentoService.verificarAtraso(med, horarioReal));
    }

    @Test
    @DisplayName("Deve cadastrar medicamento via DAO com dados validados")
    void testCadastrarMedicamento() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));

        medicamentoService.cadastrarMedicamento(med);

        ArgumentCaptor<Medicamento> captor = ArgumentCaptor.forClass(Medicamento.class);
        verify(medicamentoDAO).salvar(captor.capture());
        assertEquals("Paracetamol", captor.getValue().getNome());
        assertEquals("Joao", captor.getValue().getIdoso().getNome());
        assertEquals(Boolean.TRUE, captor.getValue().getAtivo());
    }

    @Test
    @DisplayName("Deve atualizar medicamento preservando status ativo")
    void testAtualizarMedicamento() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Medicamento existente = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        existente.setId(10L);
        existente.setAtivo(Boolean.TRUE);

        Medicamento edicao = criarMedicamento(2L, "Losartana", LocalTime.of(10, 0));
        edicao.setId(10L);
        edicao.setDosagem("50mg");

        when(medicamentoDAO.buscarPorIdDetalhado(10L)).thenReturn(existente);

        medicamentoService.atualizarMedicamento(edicao);

        ArgumentCaptor<Medicamento> captor = ArgumentCaptor.forClass(Medicamento.class);
        verify(medicamentoDAO).atualizar(captor.capture());
        assertEquals(10L, captor.getValue().getId());
        assertEquals("Losartana", captor.getValue().getNome());
        assertEquals(Boolean.TRUE, captor.getValue().getAtivo());
        assertEquals(LocalTime.of(10, 0), captor.getValue().getHorarioPrescrito());
    }

    @Test
    @DisplayName("Deve inativar medicamento sem excluir cadastro")
    void testInativarMedicamento() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Medicamento existente = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        existente.setId(10L);
        existente.setAtivo(Boolean.TRUE);

        when(medicamentoDAO.buscarPorIdDetalhado(10L)).thenReturn(existente);

        medicamentoService.inativarMedicamento(10L);

        assertEquals(Boolean.FALSE, existente.getAtivo());
        verify(medicamentoDAO).atualizar(existente);
    }

    @Test
    @DisplayName("Deve reativar medicamento inativo")
    void testAtivarDesativarMedicamentoReativa() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Medicamento existente = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        existente.setId(10L);
        existente.setAtivo(Boolean.FALSE);

        when(medicamentoDAO.buscarPorIdDetalhado(10L)).thenReturn(existente);

        medicamentoService.ativarDesativarMedicamento(10L);

        assertEquals(Boolean.TRUE, existente.getAtivo());
        verify(medicamentoDAO).atualizar(existente);
    }

    @Test
    @DisplayName("Deve rejeitar cadastro sem idoso vinculado")
    void testCadastrarMedicamentoSemIdoso() {
        logarComo(PerfilUsuario.RECEPCIONISTA);
        Medicamento med = criarMedicamento(null, "Paracetamol", LocalTime.of(8, 0));
        med.setIdoso(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> medicamentoService.cadastrarMedicamento(med));

        assertEquals("Selecione o idoso do medicamento.", ex.getMessage());
        verify(medicamentoDAO, never()).salvar(any());
    }

    @Test
    @DisplayName("Deve listar todos os medicamentos")
    void testListarTodos() {
        List<Medicamento> medicamentos = Arrays.asList(new Medicamento(), new Medicamento());
        when(medicamentoDAO.listarTodos()).thenReturn(medicamentos);

        List<Medicamento> resultado = medicamentoService.listarTodos();

        assertEquals(2, resultado.size());
        verify(medicamentoDAO).listarTodos();
    }

    @Test
    @DisplayName("Deve listar medicamentos por idoso")
    void testListarPorIdoso() {
        List<Medicamento> medicamentos = List.of(new Medicamento());
        when(medicamentoDAO.listarPorIdoso(1L)).thenReturn(medicamentos);

        List<Medicamento> resultado = medicamentoService.listarPorIdoso(1L);

        assertEquals(1, resultado.size());
        verify(medicamentoDAO).listarPorIdoso(1L);
    }

    @Test
    @DisplayName("Deve criar administracoes pendentes que ainda nao existem para o dia")
    void testListarAdministracoesPorDataCriaPendencias() {
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        med.setId(10L);
        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of())
                .thenReturn(List.of(criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE)));

        List<AdministracaoMedicamento> resultado = medicamentoService.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertEquals(1, resultado.size());
        verify(medicamentoDAO).salvarAdministracao(any(AdministracaoMedicamento.class));
    }

    @Test
    @DisplayName("Nao deve criar ou exibir pendencias para medicamento inativo")
    void testListarAdministracoesPorDataIgnoraMedicamentoInativo() {
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        med.setId(10L);
        med.setAtivo(Boolean.FALSE);

        AdministracaoMedicamento admInativa = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of(admInativa));

        List<AdministracaoMedicamento> resultado = medicamentoService.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertTrue(resultado.isEmpty());
        verify(medicamentoDAO, never()).salvarAdministracao(any(AdministracaoMedicamento.class));
    }

    @Test
    @DisplayName("Deve criar multiplas doses no mesmo dia quando houver intervalo em horas")
    void testListarAdministracoesPorDataCriaDosesPorIntervalo() {
        Medicamento med = criarMedicamento(1L, "Amoxicilina", LocalTime.of(6, 0));
        med.setId(10L);
        med.setDataInicio(LocalDate.of(2026, 4, 5));
        med.setIntervaloHoras(8);

        List<AdministracaoMedicamento> dosesGeradas = List.of(
                criarAdministracaoComHorario(med, LocalDate.of(2026, 4, 5), LocalTime.of(6, 0), StatusMedicamento.PENDENTE),
                criarAdministracaoComHorario(med, LocalDate.of(2026, 4, 5), LocalTime.of(14, 0), StatusMedicamento.PENDENTE),
                criarAdministracaoComHorario(med, LocalDate.of(2026, 4, 5), LocalTime.of(22, 0), StatusMedicamento.PENDENTE));

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of())
                .thenReturn(dosesGeradas);

        List<AdministracaoMedicamento> resultado = medicamentoService.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertEquals(3, resultado.size());
        ArgumentCaptor<AdministracaoMedicamento> captor = ArgumentCaptor.forClass(AdministracaoMedicamento.class);
        verify(medicamentoDAO, times(3)).salvarAdministracao(captor.capture());
        assertEquals(List.of(LocalTime.of(6, 0), LocalTime.of(14, 0), LocalTime.of(22, 0)),
                captor.getAllValues().stream().map(AdministracaoMedicamento::getHorarioPrevisto).toList());
    }

    @Test
    @DisplayName("Deve manter a sequencia ao virar o dia com base na data de inicio")
    void testListarAdministracoesPorDataMantemSequenciaAoVirarODia() {
        Medicamento med = criarMedicamento(1L, "Cefalexina", LocalTime.of(22, 0));
        med.setId(10L);
        med.setDataInicio(LocalDate.of(2026, 4, 4));
        med.setIntervaloHoras(8);

        List<AdministracaoMedicamento> dosesGeradas = List.of(
                criarAdministracaoComHorario(med, LocalDate.of(2026, 4, 5), LocalTime.of(6, 0), StatusMedicamento.PENDENTE),
                criarAdministracaoComHorario(med, LocalDate.of(2026, 4, 5), LocalTime.of(14, 0), StatusMedicamento.PENDENTE),
                criarAdministracaoComHorario(med, LocalDate.of(2026, 4, 5), LocalTime.of(22, 0), StatusMedicamento.PENDENTE));

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of())
                .thenReturn(dosesGeradas);

        List<AdministracaoMedicamento> resultado = medicamentoService.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertEquals(3, resultado.size());
        ArgumentCaptor<AdministracaoMedicamento> captor = ArgumentCaptor.forClass(AdministracaoMedicamento.class);
        verify(medicamentoDAO, times(3)).salvarAdministracao(captor.capture());
        assertEquals(List.of(LocalTime.of(6, 0), LocalTime.of(14, 0), LocalTime.of(22, 0)),
                captor.getAllValues().stream().map(AdministracaoMedicamento::getHorarioPrevisto).toList());
    }

    @Test
    @DisplayName("Deve marcar automaticamente administracao pendente como atrasada apos 30 minutos")
    void testAtualizaAtrasoAutomatico() {
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        med.setId(10L);
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of(adm))
                .thenReturn(List.of(adm));

        medicamentoService.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertEquals(StatusMedicamento.ATRASADO, adm.getStatus());
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Nao deve reprocessar dose cancelada como atraso")
    void testCanceladoNaoViraAtrasadoNovamente() {
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        med.setId(10L);
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.CANCELADO);
        adm.setMotivoCancelamento("Medicamento suspenso hoje");

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of(adm))
                .thenReturn(List.of(adm));

        List<AdministracaoMedicamento> resultado = medicamentoService.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertEquals(1, resultado.size());
        assertEquals(StatusMedicamento.CANCELADO, resultado.get(0).getStatus());
        verify(medicamentoDAO, never()).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Nao deve marcar dose de 23h30 como atrasada antes da meia-noite")
    void testNaoMarcaAtrasadoAntesDaViradaDoDia() {
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(23, 30));
        med.setId(10L);
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        MedicamentoService serviceNoFimDaNoite = new MedicamentoService(
                medicamentoDAO,
                () -> LocalDateTime.of(2026, 4, 5, 23, 7),
                auditoriaService);

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of(adm))
                .thenReturn(List.of(adm));

        List<AdministracaoMedicamento> resultado = serviceNoFimDaNoite.listarAdministracoesPorData(LocalDate.of(2026, 4, 5));

        assertEquals(1, resultado.size());
        assertEquals(StatusMedicamento.PENDENTE, resultado.get(0).getStatus());
        verify(medicamentoDAO, never()).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Deve marcar como tomado registrando horario real e responsavel")
    void testMarcarComoTomado() {
        Usuario usuario = logarComo(PerfilUsuario.ENFERMEIRO);
        usuario.setNome("Enfermeira Ana");

        Medicamento med = criarMedicamento(1L, "Losartana", LocalTime.of(8, 45));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        medicamentoService.marcarComoTomado(adm);

        assertEquals(StatusMedicamento.TOMADO, adm.getStatus());
        assertEquals(LocalTime.of(9, 15), adm.getHorarioReal());
        assertEquals(usuario, adm.getResponsavel());
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Deve cancelar dose com motivo e manter rastreabilidade")
    void testCancelarDose() {
        Usuario usuario = logarComo(PerfilUsuario.ENFERMEIRO);
        usuario.setNome("Enfermeira Ana");

        Medicamento med = criarMedicamento(1L, "Dipirona", LocalTime.of(9, 0));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        medicamentoService.cancelarDose(adm, "Dose duplicada criada na agenda");

        assertEquals(StatusMedicamento.CANCELADO, adm.getStatus());
        assertEquals("Dose duplicada criada na agenda", adm.getMotivoCancelamento());
        assertEquals(usuario, adm.getResponsavel());
        assertEquals(null, adm.getHorarioReal());
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Nao deve permitir marcar dose cancelada como tomada")
    void testNaoPermiteMarcarDoseCanceladaComoTomada() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Medicamento med = criarMedicamento(1L, "Dipirona", LocalTime.of(9, 0));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.CANCELADO);
        adm.setMotivoCancelamento("Dose gerada errada");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> medicamentoService.marcarComoTomado(adm));

        assertEquals("Doses canceladas nao podem ser marcadas como tomadas ou recusadas.", ex.getMessage());
        verify(medicamentoDAO, never()).atualizarAdministracao(any());
    }

    @Test
    @DisplayName("Deve impedir marcacao antes da janela permitida")
    void testMarcarAntesDaJanela() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        Medicamento med = criarMedicamento(1L, "Losartana", LocalTime.of(11, 0));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> medicamentoService.marcarComoTomado(adm));

        assertEquals("A marcacao so pode ser feita entre 10:00 e 11:30 para a dose prevista as 11:00.", ex.getMessage());
        verify(medicamentoDAO, never()).atualizarAdministracao(any());
    }

    @Test
    @DisplayName("Deve permitir marcacao exatamente no inicio da janela")
    void testMarcarNoInicioDaJanela() {
        Usuario usuario = logarComo(PerfilUsuario.ENFERMEIRO);
        MedicamentoService serviceNaBorda = new MedicamentoService(medicamentoDAO,
                () -> LocalDateTime.of(2026, 4, 5, 10, 0), auditoriaService);

        Medicamento med = criarMedicamento(1L, "Losartana", LocalTime.of(11, 0));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        serviceNaBorda.marcarComoTomado(adm);

        assertEquals(StatusMedicamento.TOMADO, adm.getStatus());
        assertEquals(LocalTime.of(10, 0), adm.getHorarioReal());
        assertEquals(usuario, adm.getResponsavel());
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Deve permitir marcacao noturna dentro da janela mesmo quando termina no dia seguinte")
    void testMarcarDoseNoturnaDentroDaJanela() {
        Usuario usuario = logarComo(PerfilUsuario.ENFERMEIRO);
        MedicamentoService serviceNoturno = new MedicamentoService(
                medicamentoDAO,
                () -> LocalDateTime.of(2026, 4, 5, 23, 7),
                auditoriaService);

        Medicamento med = criarMedicamento(1L, "Losartana", LocalTime.of(23, 30));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        serviceNoturno.marcarComoTomado(adm);

        assertEquals(StatusMedicamento.TOMADO, adm.getStatus());
        assertEquals(LocalTime.of(23, 7), adm.getHorarioReal());
        assertEquals(usuario, adm.getResponsavel());
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Deve permitir resolver dose atrasada como tomada fora da janela")
    void testMarcarAtrasadoComoTomado() {
        Usuario usuario = logarComo(PerfilUsuario.ENFERMEIRO);
        MedicamentoService serviceEmAtraso = new MedicamentoService(medicamentoDAO,
                () -> LocalDateTime.of(2026, 4, 5, 13, 0), auditoriaService);

        Medicamento med = criarMedicamento(1L, "Losartana", LocalTime.of(11, 0));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.ATRASADO);

        serviceEmAtraso.marcarComoTomado(adm, "Idoso estava em atendimento externo");

        assertEquals(StatusMedicamento.TOMADO, adm.getStatus());
        assertEquals(LocalTime.of(13, 0), adm.getHorarioReal());
        assertEquals("Idoso estava em atendimento externo", adm.getMotivoCancelamento());
        assertEquals(usuario, adm.getResponsavel());
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Deve exigir justificativa ao resolver dose atrasada como tomada")
    void testMarcarAtrasadoComoTomadoExigeJustificativa() {
        logarComo(PerfilUsuario.ENFERMEIRO);
        MedicamentoService serviceEmAtraso = new MedicamentoService(medicamentoDAO,
                () -> LocalDateTime.of(2026, 4, 5, 13, 0), auditoriaService);

        Medicamento med = criarMedicamento(1L, "Losartana", LocalTime.of(11, 0));
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.ATRASADO);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> serviceEmAtraso.marcarComoTomado(adm, "   "));

        assertEquals("Informe o motivo do atraso da dose.", ex.getMessage());
        verify(medicamentoDAO, never()).atualizarAdministracao(any());
    }

    @Test
    @DisplayName("Contagem de atrasados deve sincronizar administracoes do dia")
    void testContarAtrasadosSincronizaDia() {
        Medicamento med = criarMedicamento(1L, "Paracetamol", LocalTime.of(8, 0));
        med.setId(10L);
        AdministracaoMedicamento adm = criarAdministracao(med, LocalDate.of(2026, 4, 5), StatusMedicamento.PENDENTE);

        when(medicamentoDAO.listarTodos()).thenReturn(List.of(med));
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5)))
                .thenReturn(List.of(adm))
                .thenReturn(List.of(adm));
        when(medicamentoDAO.contarAtrasados()).thenReturn(1L);

        long resultado = medicamentoService.contarAtrasados();

        assertEquals(1L, resultado);
        verify(medicamentoDAO).contarAtrasados();
        verify(medicamentoDAO).atualizarAdministracao(adm);
    }

    @Test
    @DisplayName("Deve listar historico de administracoes")
    void testListarHistoricoAdministracoes() {
        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5))).thenReturn(List.of());
        when(medicamentoDAO.listarHistoricoAdministracoes()).thenReturn(List.of(new AdministracaoMedicamento()));

        List<AdministracaoMedicamento> resultado = medicamentoService.listarHistoricoAdministracoes();

        assertEquals(1, resultado.size());
        verify(medicamentoDAO).listarHistoricoAdministracoes();
    }

    @Test
    @DisplayName("Deve listar somente intercorrencias de medicacao relevantes")
    void testListarIntercorrenciasMedicacao() {
        AdministracaoMedicamento cancelada = criarAdministracao(
                criarMedicamento(1L, "Dipirona", LocalTime.of(9, 0)),
                LocalDate.of(2026, 4, 5),
                StatusMedicamento.CANCELADO);
        cancelada.setMotivoCancelamento("Dose suspensa pelo medico");

        AdministracaoMedicamento tomadoAtrasado = criarAdministracao(
                criarMedicamento(2L, "Losartana", LocalTime.of(11, 0)),
                LocalDate.of(2026, 4, 5),
                StatusMedicamento.TOMADO);
        tomadoAtrasado.setMotivoCancelamento("Idoso estava em consulta");

        AdministracaoMedicamento tomadoNormal = criarAdministracao(
                criarMedicamento(3L, "Vitamina C", LocalTime.of(8, 0)),
                LocalDate.of(2026, 4, 5),
                StatusMedicamento.TOMADO);

        when(medicamentoDAO.listarAdministracoesPorData(LocalDate.of(2026, 4, 5))).thenReturn(List.of());
        when(medicamentoDAO.listarHistoricoAdministracoes())
                .thenReturn(List.of(cancelada, tomadoAtrasado, tomadoNormal));

        List<AdministracaoMedicamento> resultado = medicamentoService.listarIntercorrenciasMedicacao();

        assertEquals(2, resultado.size());
        assertTrue(resultado.stream().anyMatch(item -> item.getStatus() == StatusMedicamento.CANCELADO));
        assertTrue(resultado.stream().anyMatch(item -> item.getStatus() == StatusMedicamento.TOMADO
                && "Idoso estava em consulta".equals(item.getMotivoCancelamento())));
        assertFalse(resultado.stream().anyMatch(item -> item.getStatus() == StatusMedicamento.TOMADO
                && (item.getMotivoCancelamento() == null || item.getMotivoCancelamento().isBlank())));
    }

    private Medicamento criarMedicamento(Long idosoId, String nome, LocalTime horario) {
        Idoso idoso = new Idoso();
        idoso.setId(idosoId);
        idoso.setNome("Joao");

        Medicamento medicamento = new Medicamento();
        medicamento.setIdoso(idoso);
        medicamento.setNome(nome);
        medicamento.setDosagem("500mg");
        medicamento.setHorarioPrescrito(horario);
        medicamento.setDataInicio(LocalDate.of(2026, 4, 5));
        medicamento.setObservacoes("Tomar apos cafe");
        return medicamento;
    }

    private AdministracaoMedicamento criarAdministracao(Medicamento medicamento, LocalDate data, StatusMedicamento status) {
        AdministracaoMedicamento administracao = new AdministracaoMedicamento();
        administracao.setMedicamento(medicamento);
        administracao.setData(data);
        administracao.setHorarioPrevisto(medicamento.getHorarioPrescrito());
        administracao.setStatus(status);
        return administracao;
    }

    private AdministracaoMedicamento criarAdministracaoComHorario(Medicamento medicamento, LocalDate data,
                                                                  LocalTime horarioPrevisto, StatusMedicamento status) {
        AdministracaoMedicamento administracao = criarAdministracao(medicamento, data, status);
        administracao.setHorarioPrevisto(horarioPrevisto);
        return administracao;
    }

    private Usuario logarComo(PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Usuario Teste");
        usuario.setPerfil(perfil);
        SessionManager.setUsuarioLogado(usuario);
        return usuario;
    }
}
