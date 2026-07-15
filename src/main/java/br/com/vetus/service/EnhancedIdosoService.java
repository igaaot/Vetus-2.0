package br.com.vetus.service;

import br.com.vetus.model.Idoso;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EnhancedIdosoService extends IdosoService {
    private static final Logger logger = LoggerFactory.getLogger(EnhancedIdosoService.class);

    @Override
    public void cadastrarIdoso(Idoso idoso) {
        super.cadastrarIdoso(idoso);
        logger.info("EnhancedIdosoService: cadastro de idoso {}", idoso.getNome());
    }

    @Override
    public boolean vincularAoQuarto(Long idosoId, Long quartoId) {
        boolean sucesso = super.vincularAoQuarto(idosoId, quartoId);
        if (sucesso) {
            logger.info("EnhancedIdosoService: vinculou idoso ID {} ao quarto ID {}", idosoId, quartoId);
        }
        return sucesso;
    }
}
