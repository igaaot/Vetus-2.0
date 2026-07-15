package br.com.vetus.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class JPAUtil {
    private static final Logger logger = LoggerFactory.getLogger(JPAUtil.class);
    private static final EntityManagerFactory FACTORY;

    static {
        try {
            FACTORY = Persistence.createEntityManagerFactory("vetus-pu", resolverOverrides());
            logger.info("EntityManagerFactory criado com sucesso");
            logger.info("Diretorio de execucao (user.dir): {}", System.getProperty("user.dir"));
            logger.info("JDBC URL em uso: {}", FACTORY.getProperties().get("javax.persistence.jdbc.url"));
        } catch (Exception e) {
            logger.error("Erro ao criar EntityManagerFactory: {}", e.getMessage());
            throw new ExceptionInInitializerError(e);
        }
    }

    public static EntityManager getEntityManager() {
        return FACTORY.createEntityManager();
    }

    public static void shutdown() {
        if (FACTORY != null && FACTORY.isOpen()) {
            FACTORY.close();
            logger.info("EntityManagerFactory encerrado");
        }
    }

    private static Map<String, Object> resolverOverrides() {
        Map<String, Object> overrides = new HashMap<>();
        String appDataDir = System.getProperty("vetus.appdata.dir");
        if (appDataDir == null || appDataDir.isBlank()) {
            return overrides;
        }

        Path banco = Path.of(appDataDir).resolve("data").resolve("vetusdb").toAbsolutePath();
        String jdbcUrl = "jdbc:h2:file:" + banco.toString().replace('\\', '/') + ";DB_CLOSE_ON_EXIT=TRUE";
        overrides.put("javax.persistence.jdbc.url", jdbcUrl);
        return overrides;
    }
}
