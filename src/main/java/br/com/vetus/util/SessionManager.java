package br.com.vetus.util;

import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SessionManager {
    private static final Logger logger = LoggerFactory.getLogger(SessionManager.class);
    private static volatile Usuario usuarioLogado;

    private SessionManager() {}

    public static synchronized void setUsuarioLogado(Usuario usuario) {
        usuarioLogado = usuario;
        if (usuario != null) {
            logger.info("Sess\u00e3o iniciada para: {} ({})", usuario.getNome(), usuario.getPerfil());
        }
    }

    public static synchronized Usuario getUsuarioLogado() {
        return usuarioLogado;
    }

    public static synchronized boolean isLogado() {
        return usuarioLogado != null;
    }

    public static synchronized boolean temPerfil(PerfilUsuario... perfis) {
        if (usuarioLogado == null) return false;
        for (PerfilUsuario perfil : perfis) {
            if (usuarioLogado.getPerfil() == perfil) return true;
        }
        return false;
    }

    public static synchronized void logout() {
        if (usuarioLogado != null) {
            logger.info("Sess\u00e3o encerrada para: {}", usuarioLogado.getNome());
        }
        usuarioLogado = null;
    }
}
