package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class JpaUtil {

    private static final String PERSISTENCE_UNIT_NAME = "prevcontrol-pu";
    private static EntityManagerFactory emf;

    private JpaUtil() {
    }

    public static synchronized EntityManagerFactory getEntityManagerFactory() {
        if (emf == null || !emf.isOpen()) {
            Map<String, Object> properties = buildConnectionProperties();
            emf = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT_NAME, properties);
        }
        return emf;
    }

    private static Map<String, Object> buildConnectionProperties() {
        Map<String, Object> props = new HashMap<>();

        // 1. Tenta ler de um arquivo .properties externo (se existir)
        Properties fileProps = loadExternalProperties();

        String url = firstNonBlank(
                System.getenv("PREVICONTROL_DB_URL"),
                System.getProperty("previcontrol.db.url"),
                fileProps.getProperty("db.url")
        );

        String user = firstNonBlank(
                System.getenv("PREVICONTROL_DB_USER"),
                System.getProperty("previcontrol.db.user"),
                fileProps.getProperty("db.user")
        );

        String password = firstNonBlank(
                System.getenv("PREVICONTROL_DB_PASSWORD"),
                System.getProperty("previcontrol.db.password"),
                fileProps.getProperty("db.password")
        );

        if (url == null || user == null || password == null) {
            throw new IllegalStateException(
                    "Configuração do banco não encontrada. Defina PREVICONTROL_DB_URL, " +
                            "PREVICONTROL_DB_USER e PREVICONTROL_DB_PASSWORD ou crie um arquivo previcontrol.properties externo."
            );
        }

        props.put("jakarta.persistence.jdbc.url", url);
        props.put("jakarta.persistence.jdbc.user", user);
        props.put("jakarta.persistence.jdbc.password", password);

        return props;
    }

    private static Properties loadExternalProperties() {
        Properties props = new Properties();
        List<Path> candidates = List.of(
                Path.of("previcontrol.properties"),
                Path.of("C:/PreviControl/previcontrol.properties")
        );

        for (Path path : candidates) {
            if (Files.isRegularFile(path)) {
                try (InputStream in = Files.newInputStream(path)) {
                    props.load(in);
                    break;
                } catch (IOException e) {
                    throw new IllegalStateException("Falha ao ler arquivo de configuração externo: " + path, e);
                }
            }
        }
        return props;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    public static EntityManager getEntityManager() {
        return getEntityManagerFactory().createEntityManager();
    }

    public static synchronized void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}