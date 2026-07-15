package br.com.vetus.model;

public class DashboardNotificacao {
    private final String titulo;
    private final String descricao;
    private final String prioridade;

    public DashboardNotificacao(String titulo, String descricao, String prioridade) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.prioridade = prioridade;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getPrioridade() {
        return prioridade;
    }
}
