package br.com.vetus.util;

public final class AtividadeNavegacaoContext {
    private static Long idosoSelecionadoId;

    private AtividadeNavegacaoContext() {
    }

    public static synchronized void definirIdosoSelecionadoId(Long idosoId) {
        idosoSelecionadoId = idosoId;
    }

    public static synchronized Long consumirIdosoSelecionadoId() {
        Long id = idosoSelecionadoId;
        idosoSelecionadoId = null;
        return id;
    }
}
