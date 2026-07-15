package br.com.vetus.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class HistoricoDiarioItem {
    private final LocalDate data;
    private final LocalTime horario;
    private final String categoria;
    private final String idoso;
    private final String descricao;
    private final String status;
    private final String responsavel;

    public HistoricoDiarioItem(LocalDate data, LocalTime horario, String categoria, String idoso,
                               String descricao, String status, String responsavel) {
        this.data = data;
        this.horario = horario;
        this.categoria = categoria;
        this.idoso = idoso;
        this.descricao = descricao;
        this.status = status;
        this.responsavel = responsavel;
    }

    public LocalDate getData() {
        return data;
    }

    public LocalTime getHorario() {
        return horario;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getIdoso() {
        return idoso;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getStatus() {
        return status;
    }

    public String getResponsavel() {
        return responsavel;
    }
}
