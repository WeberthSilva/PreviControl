package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BackupUtil {

    public static Path realizarBackup() throws IOException {
        Path pasta = Path.of("backups");
        Files.createDirectories(pasta);

        String data = LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS")
        );

        Path destino = pasta.resolve(
            "backup_prevcontrol_" + data + ".zip"
        ).toAbsolutePath();

        EntityManager em = JpaUtil.getEntityManager();

        try {
            em.unwrap(Session.class).doWork(conexao -> {
                try (var comando = conexao.createStatement()) {
                    String caminho = destino.toString()
                        .replace("\\", "/")
                        .replace("'", "''");

                    comando.execute("BACKUP TO '" + caminho + "'");
                }
            });

            return destino;
        } catch (Exception e) {
            throw new IOException("Falha no backup", e);
        } finally {
            em.close();
        }
    }
}