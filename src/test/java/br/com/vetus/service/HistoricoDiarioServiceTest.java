package br.com.vetus.service;

import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Atividade;
import br.com.vetus.model.HistoricoDiarioItem;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.Medicamento;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.StatusMedicamento;
import br.com.vetus.model.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Testes do HistoricoDiarioService")
class HistoricoDiarioServiceTest {

    @Test
    @DisplayName("Deve consolidar historico diario de medicamentos, atividades e ocorrencias")
    void testConsolidarHistoricoDiario() {
        MedicamentoService medicamentoService = mock(MedicamentoService.class);
        AtividadeService atividadeService = mock(AtividadeService.class);
        OcorrenciaService ocorrenciaService = mock(OcorrenciaService.class);
        HistoricoDiarioService historicoDiarioService =
                new HistoricoDiarioService(medicamentoService, atividadeService, ocorrenciaService);

        LocalDate data = LocalDate.of(2026, 4, 6);

        when(medicamentoService.listarAdministracoesPorData(data)).thenReturn(List.of(criarAdministracaoMedicamento()));
        when(atividadeService.listarPorData(data)).thenReturn(List.of(criarAtividade()));
        when(ocorrenciaService.listarPorData(data)).thenReturn(List.of(criarOcorrencia()));

        List<HistoricoDiarioItem> itens = historicoDiarioService.listarPorData(data);

        assertEquals(3, itens.size());
        assertEquals("Atividade", itens.get(0).getCategoria());
        assertEquals("Medicamento", itens.get(1).getCategoria());
        assertEquals("Ocorrência", itens.get(2).getCategoria());
        assertEquals("Registrada", itens.get(2).getStatus());
        assertEquals("Enfermeira Ana", itens.get(2).getResponsavel());
    }

    private AdministracaoMedicamento criarAdministracaoMedicamento() {
        Idoso idoso = new Idoso();
        idoso.setNome("Maria");

        Medicamento medicamento = new Medicamento();
        medicamento.setNome("Losartana");
        medicamento.setDosagem("50mg");
        medicamento.setHorarioPrescrito(LocalTime.of(8, 0));
        medicamento.setIdoso(idoso);

        Usuario usuario = new Usuario();
        usuario.setNome("Enfermeira Ana");

        AdministracaoMedicamento administracao = new AdministracaoMedicamento();
        administracao.setMedicamento(medicamento);
        administracao.setStatus(StatusMedicamento.TOMADO);
        administracao.setHorarioReal(LocalTime.of(8, 5));
        administracao.setResponsavel(usuario);
        return administracao;
    }

    private Atividade criarAtividade() {
        Idoso idoso = new Idoso();
        idoso.setNome("Jose");

        Usuario usuario = new Usuario();
        usuario.setNome("Enfermeira Ana");

        Atividade atividade = new Atividade();
        atividade.setIdoso(idoso);
        atividade.setDescricao("Cafe da manha");
        atividade.setHorario(LocalTime.of(7, 30));
        atividade.setRealizada(true);
        atividade.setResponsavel(usuario);
        return atividade;
    }

    private Ocorrencia criarOcorrencia() {
        Idoso idoso = new Idoso();
        idoso.setNome("Clara");

        Usuario usuario = new Usuario();
        usuario.setNome("Enfermeira Ana");

        Ocorrencia ocorrencia = new Ocorrencia();
        ocorrencia.setIdoso(idoso);
        ocorrencia.setDescricao("Pressao aferida apos tontura");
        ocorrencia.setData(LocalDateTime.of(2026, 4, 6, 9, 0));
        ocorrencia.setResponsavel(usuario);
        return ocorrencia;
    }
}
