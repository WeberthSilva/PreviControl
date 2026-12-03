package org.example.previcontrol.dao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BackupUtil {

    public static Path realizarBackup() throws IOException {
        Path origem = Paths.get("dados", "prevcontrol.mv.db");
        if (!Files.exists(origem)) {
            throw new IOException("Arquivo do banco de dados não encontrado em: " + origem.toAbsolutePath());
        }
        Path pastaBackup = Paths.get("backups");
        Files.createDirectories(pastaBackup);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path destino = pastaBackup.resolve("backup_prevcontrol_" + timestamp + ".mv.db");

        Files.copy(origem, destino, StandardCopyOption.REPLACE_EXISTING);
        return destino.toAbsolutePath();
    }
}