package br.com.vetus.service;

import br.com.vetus.model.Quarto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EnhancedQuartoService extends QuartoService {
    private static final Logger logger = LoggerFactory.getLogger(EnhancedQuartoService.class);

    @Override
    public void cadastrarQuarto(Quarto quarto) {
        super.cadastrarQuarto(quarto);
        logger.info("EnhancedQuartoService: cadastro de quarto {}", quarto.getNumero());
    }
}
