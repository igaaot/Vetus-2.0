package br.com.vetus.model;

import java.time.LocalTime;

public class DashboardAgendaItem {
    private final LocalTime horario;
    private final String idoso;
    private final String descricao;
    private final String status;
    private final String categoria;

    public DashboardAgendaItem(LocalTime horario, String idoso, String descricao, String status, String categoria) {
        this.horario = horario;
        this.idoso = idoso;
        this.descricao = descricao;
        this.status = status;
        this.categoria = categoria;
    }

    public LocalTime getHorario() {
        return horario;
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

    public String getCategoria() {
        return categoria;
    }
}
