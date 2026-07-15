package br.com.vetus.service;

import br.com.vetus.model.AdministracaoMedicamento;
import br.com.vetus.model.Atividade;
import br.com.vetus.model.HistoricoDiarioItem;
import br.com.vetus.model.Ocorrencia;
import br.com.vetus.model.StatusMedicamento;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HistoricoDiarioService {
    private final MedicamentoService medicamentoService;
    private final AtividadeService atividadeService;
    private final OcorrenciaService ocorrenciaService;

    public HistoricoDiarioService() {
        this(new MedicamentoService(), new AtividadeService(), new OcorrenciaService());
    }

    public HistoricoDiarioService(MedicamentoService medicamentoService,
                                  AtividadeService atividadeService,
                                  OcorrenciaService ocorrenciaService) {
        this.medicamentoService = medicamentoService;
        this.atividadeService = atividadeService;
        this.ocorrenciaService = ocorrenciaService;
    }

    public List<HistoricoDiarioItem> listarPorData(LocalDate data) {
        LocalDate dataReferencia = data != null ? data : LocalDate.now();
        List<HistoricoDiarioItem> itens = new ArrayList<>();

        for (AdministracaoMedicamento administracao : medicamentoService.listarAdministracoesPorData(dataReferencia)) {
            if (administracao.getMedicamento() == null) {
                continue;
            }
            String nomeIdoso = administracao.getMedicamento().getIdoso() != null
                    ? administracao.getMedicamento().getIdoso().getNome()
                    : "Sem idoso";
            String descricao = "Medicamento: " + administracao.getMedicamento().getNome()
                    + " (" + administracao.getMedicamento().getDosagem() + ")";
            if (administracao.getStatus() == StatusMedicamento.CANCELADO
                    && administracao.getMotivoCancelamento() != null
                    && !administracao.getMotivoCancelamento().isBlank()) {
                descricao += " | Motivo: " + administracao.getMotivoCancelamento().trim();
            }
            String responsavel = administracao.getResponsavel() != null ? administracao.getResponsavel().getNome() : "--";
            LocalTime horario = administracao.getHorarioReal() != null
                    ? administracao.getHorarioReal()
                    : horarioPrevisto(administracao);
            itens.add(new HistoricoDiarioItem(
                    dataReferencia,
                    horario,
                    "Medicamento",
                    nomeIdoso,
                    descricao,
                    traduzirStatusMedicamento(administracao.getStatus()),
                    responsavel));
        }

        for (Atividade atividade : atividadeService.listarPorData(dataReferencia)) {
            String nomeIdoso = atividade.getIdoso() != null ? atividade.getIdoso().getNome() : "Sem idoso";
            String responsavel = atividade.getResponsavel() != null ? atividade.getResponsavel().getNome() : "--";
            itens.add(new HistoricoDiarioItem(
                    dataReferencia,
                    atividade.getHorario(),
                    "Atividade",
                    nomeIdoso,
                    atividade.getDescricao(),
                    atividade.isRealizada() ? "Realizada" : "Pendente",
                    responsavel));
        }

        for (Ocorrencia ocorrencia : ocorrenciaService.listarPorData(dataReferencia)) {
            String nomeIdoso = ocorrencia.getIdoso() != null ? ocorrencia.getIdoso().getNome() : "Sem idoso";
            String responsavel = ocorrencia.getResponsavel() != null ? ocorrencia.getResponsavel().getNome() : "--";
            itens.add(new HistoricoDiarioItem(
                    dataReferencia,
                    ocorrencia.getData() != null ? ocorrencia.getData().toLocalTime() : null,
                    "Ocorrência",
                    nomeIdoso,
                    ocorrencia.getDescricao(),
                    "Registrada",
                    responsavel));
        }

        itens.sort(Comparator.comparing(HistoricoDiarioItem::getHorario, Comparator.nullsLast(LocalTime::compareTo))
                .thenComparing(HistoricoDiarioItem::getCategoria)
                .thenComparing(HistoricoDiarioItem::getIdoso));
        return itens;
    }

    private String traduzirStatusMedicamento(StatusMedicamento status) {
        if (status == null) {
            return "Pendente";
        }
        return switch (status) {
            case TOMADO -> "Tomado";
            case ATRASADO -> "Atrasado";
            case RECUSADO -> "Recusado";
            case CANCELADO -> "Cancelado";
            case PENDENTE -> "Pendente";
        };
    }

    private LocalTime horarioPrevisto(AdministracaoMedicamento administracao) {
        if (administracao == null) {
            return null;
        }
        if (administracao.getHorarioPrevisto() != null) {
            return administracao.getHorarioPrevisto();
        }
        return administracao.getMedicamento() != null
                ? administracao.getMedicamento().getHorarioPrescrito()
                : null;
    }
}
