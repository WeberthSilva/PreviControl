package org.example.previcontrol.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.hibernate.Session;

public class BackupUtil {

    private static final String HOST = "localhost";
    private static final String PORT = "5432";
    private static final String DB_NAME = "prevcontrol";
    private static final String DB_USER = "postgres";
    private static final String DB_PASSWORD = System.getenv().getOrDefault("PREVI_DB_PASSWORD", "12345");

    // Ordem segura para apagar/inserir respeitando chaves estrangeiras
    private static final List<String> TABELAS_ORDEM = List.of(
            "pagamento",
            "documento",
            "pedido_aposentadoria",
            "cliente",
            "advogado"
    );

    public static Path realizarBackup() throws IOException {
        Path pasta = Path.of("backups");
        Files.createDirectories(pasta);

        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS")
        );
        Path destino = pasta.resolve("backup_prevcontrol_" + timestamp + ".sql").toAbsolutePath();

        Path pgDump = localizarExecutavel("pg_dump.exe", "pg_dump");
        if (pgDump != null) {
            List<String> comando = new ArrayList<>();
            comando.add(pgDump.toString());
            comando.add("-h");
            comando.add(HOST);
            comando.add("-p");
            comando.add(PORT);
            comando.add("-U");
            comando.add(DB_USER);
            comando.add("-F");
            comando.add("p");
            comando.add("--clean");
            comando.add("--if-exists");
            comando.add("-f");
            comando.add(destino.toString());
            comando.add(DB_NAME);

            executarComandoPostgres(comando);
            return destino;
        }

        // Fallback via JDBC/JPA quando pg_dump não está no PATH nem nas pastas padrão
        gerarBackupSqlViaBanco(destino);
        return destino;
    }

    public static void restaurarBackup(Path arquivoBackup) throws IOException {
        if (arquivoBackup == null || !Files.exists(arquivoBackup)) {
            throw new IOException("Arquivo de backup não encontrado.");
        }

        Path psql = localizarExecutavel("psql.exe", "psql");
        if (psql != null && arquivoBackup.toString().toLowerCase(Locale.ROOT).endsWith(".sql")) {
            JpaUtil.close();
            try {
                List<String> comando = new ArrayList<>();
                comando.add(psql.toString());
                comando.add("-h");
                comando.add(HOST);
                comando.add("-p");
                comando.add(PORT);
                comando.add("-U");
                comando.add(DB_USER);
                comando.add("-d");
                comando.add(DB_NAME);
                comando.add("-v");
                comando.add("ON_ERROR_STOP=1");
                comando.add("-f");
                comando.add(arquivoBackup.toAbsolutePath().toString());

                executarComandoPostgres(comando);
                return;
            } finally {
                JpaUtil.getEntityManagerFactory();
            }
        }

        // Fallback via JDBC/JPA para restaurar o arquivo .sql gerado pela aplicação
        restaurarSqlViaBanco(arquivoBackup);
    }

    private static Path localizarExecutavel(String nomeWindows, String nomeUnix) {
        // 1. Tenta direto pelo PATH do sistema
        if (comandoDisponivel(nomeWindows)) {
            return Paths.get(nomeWindows);
        }
        if (comandoDisponivel(nomeUnix)) {
            return Paths.get(nomeUnix);
        }

        // 2. Procura nas instalações padrão do PostgreSQL no Windows
        List<Path> bases = List.of(
                Paths.get("C:\\Program Files\\PostgreSQL"),
                Paths.get("C:\\Program Files (x86)\\PostgreSQL")
        );

        for (Path base : bases) {
            if (!Files.isDirectory(base)) {
                continue;
            }
            try (var stream = Files.list(base)) {
                List<Path> versoes = stream
                        .filter(Files::isDirectory)
                        .sorted(Collections.reverseOrder())
                        .toList();
                for (Path versao : versoes) {
                    Path candidato = versao.resolve("bin").resolve(nomeWindows);
                    if (Files.isRegularFile(candidato)) {
                        return candidato;
                    }
                }
            } catch (IOException ignored) {
            }
        }

        return null;
    }

    private static boolean comandoDisponivel(String executavel) {
        try {
            ProcessBuilder pb = new ProcessBuilder(executavel, "--version");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            int exit = p.waitFor();
            return exit == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static void executarComandoPostgres(List<String> comando) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(comando);
        pb.redirectErrorStream(true);
        Map<String, String> env = pb.environment();
        env.put("PGPASSWORD", DB_PASSWORD);

        try {
            Process processo = pb.start();
            String saida = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int codigoSaida = processo.waitFor();
            if (codigoSaida != 0) {
                throw new IOException(
                        "Comando PostgreSQL falhou (código " + codigoSaida + ").\n" + saida.trim()
                );
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Execução do comando de backup/restauração interrompida.", e);
        }
    }

    private static void gerarBackupSqlViaBanco(Path destino) throws IOException {
        StringBuilder sql = new StringBuilder();
        sql.append("-- Backup lógico PreviControl gerado em ").append(LocalDateTime.now()).append("\n");
        sql.append("BEGIN;\n\n");

        List<String> reversa = new ArrayList<>(TABELAS_ORDEM);
        Collections.reverse(reversa);
        for (String tabela : reversa) {
            sql.append("DELETE FROM ").append(tabela).append(";\n");
        }
        sql.append("\n");

        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.unwrap(Session.class).doWork(conn -> exportarTabelas(conn, sql));
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new IOException("Falha ao exportar dados do banco: " + e.getMessage(), e);
        } finally {
            em.close();
        }

        sql.append("\nCOMMIT;\n");
        Files.writeString(destino, sql.toString(), StandardCharsets.UTF_8);
    }

    private static void exportarTabelas(Connection conn, StringBuilder sql) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        for (String tabela : TABELAS_ORDEM) {
            if (!tabelaExiste(meta, tabela)) {
                continue;
            }
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM " + tabela)) {
                ResultSetMetaData rsMeta = rs.getMetaData();
                int cols = rsMeta.getColumnCount();
                if (cols == 0) {
                    continue;
                }

                StringBuilder colNames = new StringBuilder();
                for (int i = 1; i <= cols; i++) {
                    if (i > 1) {
                        colNames.append(", ");
                    }
                    colNames.append(rsMeta.getColumnName(i));
                }

                while (rs.next()) {
                    StringBuilder vals = new StringBuilder();
                    for (int i = 1; i <= cols; i++) {
                        if (i > 1) {
                            vals.append(", ");
                        }
                        vals.append(formatarValorSql(rs.getObject(i), rsMeta.getColumnType(i)));
                    }
                    sql.append("INSERT INTO ")
                            .append(tabela)
                            .append(" (").append(colNames).append(") VALUES (")
                            .append(vals)
                            .append(");\n");
                }
                sql.append("\n");
            }
        }
    }

    private static void restaurarSqlViaBanco(Path arquivoBackup) throws IOException {
        String conteudo = Files.readString(arquivoBackup, StandardCharsets.UTF_8);
        List<String> comandos = dividirComandosSql(conteudo);

        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.unwrap(org.hibernate.Session.class).doWork(conn -> {
                for (String cmd : comandos) {
                    String limpo = cmd.trim();
                    if (limpo.isEmpty()
                            || limpo.equalsIgnoreCase("BEGIN")
                            || limpo.equalsIgnoreCase("COMMIT")) {
                        continue;
                    }
                    try (Statement st = conn.createStatement()) {
                        st.execute(limpo);
                    }
                }
                ajustarSequences(conn);
            });
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw new IOException("Falha ao restaurar backup: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    private static void ajustarSequences(Connection conn) throws SQLException {
        for (String tabela : TABELAS_ORDEM) {
            String sqlSeq = "SELECT setval(pg_get_serial_sequence('" + tabela + "', 'id'), "
                    + "COALESCE((SELECT MAX(id) FROM " + tabela + "), 1), true)";
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sqlSeq)) {
                // executa ajuste de sequence quando existir coluna id serial
            } catch (SQLException ignored) {
                // ignora se a tabela não tiver sequence padrão
            }
        }
    }

    private static boolean tabelaExiste(DatabaseMetaData meta, String tabela) throws SQLException {
        try (ResultSet rs = meta.getTables(null, "public", tabela, new String[]{"TABLE"})) {
            if (rs.next()) {
                return true;
            }
        }
        try (ResultSet rs = meta.getTables(null, "public", tabela.toUpperCase(Locale.ROOT), new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private static String formatarValorSql(Object val, int sqlType) {
        if (val == null) {
            return "NULL";
        }
        if (val instanceof Boolean b) {
            return b ? "TRUE" : "FALSE";
        }
        if (val instanceof Number) {
            return val.toString();
        }
        switch (sqlType) {
            case Types.BIT, Types.BOOLEAN -> {
                return Boolean.parseBoolean(val.toString()) ? "TRUE" : "FALSE";
            }
            default -> {
                String escapado = val.toString().replace("'", "''");
                return "'" + escapado + "'";
            }
        }
    }

    private static List<String> dividirComandosSql(String script) {
        List<String> comandos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean emAspasSimples = false;

        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            if (c == '\'') {
                if (emAspasSimples && i + 1 < script.length() && script.charAt(i + 1) == '\'') {
                    atual.append("''");
                    i++;
                    continue;
                }
                emAspasSimples = !emAspasSimples;
                atual.append(c);
            } else if (c == ';' && !emAspasSimples) {
                comandos.add(atual.toString());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }

        if (!atual.toString().isBlank()) {
            comandos.add(atual.toString());
        }
        return comandos;
    }
}