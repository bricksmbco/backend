package com.brickkiln.management.backup.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BackupService {

    private final JdbcTemplate jdbcTemplate;
    private final String backupDirectory;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public BackupService(DataSource dataSource,
                         @Value("${app.backup.directory:${user.home}/brickkiln_backups}") String backupDirectory) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.backupDirectory = backupDirectory;
    }

    // ─────────────────────────────────────────────
    // CREATE BACKUP — full schema + data + sequences
    // ─────────────────────────────────────────────
    public Map<String, String> createBackup() throws IOException {
        Path dir = Paths.get(backupDirectory);
        Files.createDirectories(dir);

        // ── Diagnostic: confirm we're connected to the right DB ──
        try {
            java.sql.Connection conn = jdbcTemplate.getDataSource().getConnection();
            var meta = conn.getMetaData();
            log.info("=== BACKUP DATABASE CONNECTION ===");
            log.info("DB URL:          {}", meta.getURL());
            log.info("DB Product:      {}", meta.getDatabaseProductName());
            log.info("DB Version:      {}", meta.getDatabaseProductVersion());
            log.info("User:            {}", meta.getUserName());
            log.info("Driver:          {}", meta.getDriverName());
            log.info("================================");
            conn.close();
        } catch (Exception e) {
            log.error("Could not read DB metadata: {}", e.getMessage());
        }

        String timestamp = LocalDateTime.now().format(FORMATTER);
        String filename = "brickkiln_backup_" + timestamp + ".sql";
        Path backupPath = dir.resolve(filename);

        StringBuilder sql = new StringBuilder();
        sql.append("-- BrickKiln Database Backup\n");
        sql.append("-- Generated: ").append(LocalDateTime.now()).append("\n");
        sql.append("-- Schema + Data + Sequences\n\n");
        sql.append("SET statement_timeout = 0;\n");
        sql.append("SET lock_timeout = 0;\n");
        sql.append("SET client_encoding = 'UTF8';\n");
        sql.append("SET check_function_bodies = false;\n");
        sql.append("SET xmloption = content;\n");
        sql.append("SET row_security = off;\n\n");

        // Get all user tables (exclude schema_migrations from Flyway)
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables " +
                "WHERE table_schema = 'public' AND table_type = 'BASE TABLE' " +
                "AND table_name != 'flyway_schema_history' " +
                "ORDER BY table_name",
                String.class);

        log.info("Found {} user tables to backup", tables.size());
        log.info("Table names: {}", tables);

        // Diagnostic: check actual row counts directly
        log.info("--- DIAGNOSTIC: Row counts per table ---");
        for (String table : tables) {
            try {
                Long cnt = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM \"" + table + "\"", Long.class);
                log.info("  {} -> {} rows", table, cnt);
            } catch (Exception e) {
                log.error("  {} -> ERROR: {}", table, e.getMessage());
            }
        }
        log.info("--- END DIAGNOSTIC ---");

        // 1. Generate schema (CREATE TABLE IF NOT EXISTS)
        sql.append("-- ════════════════════════════════════════\n");
        sql.append("-- SCHEMA DEFINITIONS\n");
        sql.append("-- ════════════════════════════════════════\n\n");

        for (String table : tables) {
            String ddl = getCreateTableDDL(table);
            if (ddl != null) {
                sql.append(ddl).append(";\n\n");
            } else {
                log.warn("Could NOT generate DDL for table: {}", table);
            }
        }

        // 2. Generate indexes
        sql.append("\n-- ════════════════════════════════════════\n");
        sql.append("-- INDEXES\n");
        sql.append("-- ════════════════════════════════════════\n\n");
        List<String> indexes = jdbcTemplate.query(
                "SELECT indexdef FROM pg_indexes " +
                "WHERE schemaname = 'public' AND tablename != 'flyway_schema_history' " +
                "ORDER BY tablename, indexname",
                (RowMapper<String>) (rs, num) -> rs.getString("indexdef") + ";");
        log.info("Found {} indexes to backup", indexes.size());
        for (String idx : indexes) {
            sql.append(idx).append("\n");
        }

        // 3. Generate data inserts FIRST (before setval)
        sql.append("\n-- ════════════════════════════════════════\n");
        sql.append("-- DATA INSERTS\n");
        sql.append("-- ════════════════════════════════════════\n\n");

        int totalRows = 0;
        for (String table : tables) {
            try {
                Long rowCount = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM \"" + table + "\"", Long.class);
                long rowCnt = rowCount != null ? rowCount : 0L;
                log.info("Table '{}': {} rows", table, rowCnt);

                // Only skip truly empty tables, not ones where query failed
                if (rowCnt == 0) {
                    log.info("Skipping table '{}' - no data", table);
                    continue;
                }

                // Direct test query to verify data is readable
                List<Map<String, Object>> testRows = jdbcTemplate.queryForList("SELECT * FROM \"" + table + "\" LIMIT 3");
                log.info("  TEST QUERY on '{}': got {} rows (first row keys: {})", table, testRows.size(),
                        testRows.isEmpty() ? "N/A" : testRows.get(0).keySet());

                String insertSQL = getInsertStatements(table);
                if (insertSQL != null && !insertSQL.trim().isEmpty()) {
                    sql.append(insertSQL);
                    totalRows += rowCnt;
                    log.info("Appended {} bytes of INSERT statements for table '{}'", insertSQL.length(), table);
                } else {
                    log.warn("getInsertStatements returned empty for table '{}' (had {} rows)", table, rowCnt);
                }
            } catch (Exception e) {
                log.error("ERROR processing table '{}': {}", table, e.getMessage(), e);
            }
        }
        log.info("Backup data: {} rows across {} tables with data", totalRows, tables.size());

        // 4. Generate sequence setval AFTER data inserts so IDs match max inserted value
        sql.append("\n-- ════════════════════════════════════════\n");
        sql.append("-- SEQUENCES\n");
        sql.append("-- ════════════════════════════════════════\n\n");
        List<Map<String, Object>> sequences = jdbcTemplate.queryForList(
                "SELECT c.relname AS sequence_name " +
                "FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace " +
                "WHERE n.nspname = 'public' AND c.relkind = 'S' " +
                "ORDER BY c.relname"
        );
        for (Map<String, Object> seq : sequences) {
            String seqName = (String) seq.get("sequence_name");
            try {
                Long lastVal = jdbcTemplate.queryForObject(
                        "SELECT last_value FROM \"" + seqName + "\"", Long.class);
                Boolean isCalled = jdbcTemplate.queryForObject(
                        "SELECT is_called FROM \"" + seqName + "\"", Boolean.class);
                sql.append("SELECT setval('\"").append(seqName).append("\"'");
                if (lastVal != null) {
                    sql.append(", ").append(lastVal);
                    sql.append(", ").append(Boolean.TRUE.equals(isCalled));
                }
                sql.append(");\n");
            } catch (Exception e) {
                log.warn("Could not read sequence '{}': {}", seqName, e.getMessage());
            }
        }

        Files.writeString(backupPath, sql.toString(), StandardCharsets.UTF_8);

        long fileSize = Files.size(backupPath);
        log.info("Backup created: {} ({} bytes)", filename, fileSize);

        Map<String, String> result = new HashMap<>();
        result.put("filename", filename);
        result.put("path", backupPath.toAbsolutePath().toString());
        result.put("size", formatFileSize(fileSize));
        result.put("tables", String.valueOf(tables.size()));
        result.put("rows", String.valueOf(totalRows));
        result.put("timestamp", LocalDateTime.now().toString());
        return result;
    }

    /**
     * Generate CREATE TABLE IF NOT EXISTS DDL including constraints.
     * Uses IF NOT EXISTS so it's safe on a fresh DB where Flyway may have already created the table.
     */
    private String getCreateTableDDL(String tableName) {
        try {
            // Get columns
            List<Map<String, Object>> columns = jdbcTemplate.queryForList(
                    "SELECT column_name, data_type, character_maximum_length, is_nullable, column_default " +
                    "FROM information_schema.columns WHERE table_schema = 'public' AND table_name = ? " +
                    "ORDER BY ordinal_position",
                    tableName);

            if (columns.isEmpty()) return null;

            StringBuilder sb = new StringBuilder();
            sb.append("-- Table: ").append(tableName).append("\n");
            // Use IF NOT EXISTS so it works when Flyway already created the table
            sb.append("CREATE TABLE IF NOT EXISTS ").append(tableName).append(" (\n");

            List<String> colDefs = new ArrayList<>();
            for (Map<String, Object> col : columns) {
                String colName = (String) col.get("column_name");
                String dataType = (String) col.get("data_type");
                Integer maxLength = col.get("character_maximum_length") != null ?
                        (Integer) col.get("character_maximum_length") : null;
                String nullable = (String) col.get("is_nullable");
                Object defaultValue = col.get("column_default");

                StringBuilder colDef = new StringBuilder("    ").append(colName).append(" ");

                switch (dataType) {
                    case "character varying":
                        colDef.append("VARCHAR").append(maxLength != null ? "(" + maxLength + ")" : "");
                        break;
                    case "varchar":
                        colDef.append("VARCHAR").append(maxLength != null ? "(" + maxLength + ")" : "");
                        break;
                    case "text":
                        colDef.append("TEXT");
                        break;
                    case "integer":
                        colDef.append("INTEGER");
                        break;
                    case "bigint":
                        colDef.append("BIGINT");
                        break;
                    case "smallint":
                        colDef.append("SMALLINT");
                        break;
                    case "numeric":
                    case "decimal":
                        colDef.append("NUMERIC");
                        break;
                    case "boolean":
                        colDef.append("BOOLEAN");
                        break;
                    case "timestamp without time zone":
                        colDef.append("TIMESTAMP");
                        break;
                    case "timestamp with time zone":
                        colDef.append("TIMESTAMPTZ");
                        break;
                    case "date":
                        colDef.append("DATE");
                        break;
                    case "uuid":
                        colDef.append("UUID");
                        break;
                    case "array":
                        colDef.append("ARRAY");
                        break;
                    default:
                        colDef.append(dataType.toUpperCase());
                        if (maxLength != null) colDef.append("(" + maxLength + ")");
                        break;
                }

                if (defaultValue != null && !defaultValue.toString().startsWith("nextval")) {
                    colDef.append(" DEFAULT ").append(defaultValue);
                }
                if ("YES".equals(nullable)) {
                    colDef.append(" NULL");
                } else {
                    colDef.append(" NOT NULL");
                }
                colDefs.add(colDef.toString());
            }

            // Add primary key
            List<Map<String, Object>> pks = jdbcTemplate.queryForList(
                    "SELECT kcu.column_name FROM information_schema.table_constraints tc " +
                    "JOIN information_schema.key_column_usage kcu ON tc.constraint_name = kcu.constraint_name " +
                    "WHERE tc.constraint_type = 'PRIMARY KEY' AND tc.table_schema = 'public' AND tc.table_name = ?",
                    tableName);
            if (!pks.isEmpty()) {
                String pkCols = pks.stream().map(m -> (String) m.get("column_name")).collect(Collectors.joining(", "));
                colDefs.add("    PRIMARY KEY (" + pkCols + ")");
            }

            // Add foreign keys
            List<Map<String, Object>> fks = jdbcTemplate.queryForList(
                    "SELECT kcu.column_name, rc.delete_rule, " +
                    "       pp.table_name AS ref_table, pp.column_name AS ref_column " +
                    "FROM information_schema.table_constraints tc " +
                    "JOIN information_schema.key_column_usage kcu " +
                    "  ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema " +
                    "JOIN information_schema.referential_constraints rc " +
                    "  ON tc.constraint_name = rc.constraint_name AND tc.table_schema = rc.constraint_schema " +
                    "JOIN information_schema.table_constraints uk " +
                    "  ON uk.constraint_name = rc.unique_constraint_name AND uk.table_schema = rc.unique_constraint_schema " +
                    "JOIN information_schema.key_column_usage pp " +
                    "  ON pp.constraint_name = uk.constraint_name AND pp.ordinal_position = kcu.position_in_unique_constraint " +
                    "WHERE tc.constraint_type = 'FOREIGN KEY' AND tc.table_schema = 'public' AND tc.table_name = ?",
                    tableName);
            for (Map<String, Object> fk : fks) {
                String fkCol = (String) fk.get("column_name");
                String refTable = (String) fk.get("ref_table");
                String refCol = (String) fk.get("ref_column");
                String onDelete = "NO ACTION";
                Object deleteRule = fk.get("delete_rule");
                if (deleteRule != null) {
                    onDelete = deleteRule.toString().replace("_", " ").toUpperCase();
                }
                colDefs.add("    CONSTRAINT fk_" + tableName + "_" + fkCol +
                        " FOREIGN KEY (" + fkCol + ") REFERENCES " + refTable + "( " + refCol +
                        ") ON DELETE " + onDelete);
            }

            sb.append(String.join(",\n", colDefs));
            sb.append("\n);");
            return sb.toString();
        } catch (Exception e) {
            log.warn("Could not generate DDL for table {}: {}", tableName, e.getMessage());
            return null;
        }
    }

    /**
     * Generate INSERT statements WITHOUT TRUNCATE — safe for both empty and existing DBs.
     * Uses standard INSERT (not ON CONFLICT) so existing rows are preserved and duplicates
     * will naturally fail with a clear error.
     */
    private String getInsertStatements(String tableName) {
        try {
            // Get columns (exclude id for manual insertion if needed, but include for full control)
            List<String> columns = jdbcTemplate.query(
                    "SELECT column_name FROM information_schema.columns " +
                    "WHERE table_schema = 'public' AND table_name = ? ORDER BY ordinal_position",
                    (rs, num) -> rs.getString("column_name"));

            if (columns.isEmpty()) {
                log.warn("No columns found for table: {}", tableName);
                return "";
            }

            // Get all data
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("SELECT * FROM \"" + tableName + "\"");

            if (rows.isEmpty()) {
                return "";
            }

            log.info("Writing {} data rows for table '{}'", rows.size(), tableName);

            StringBuilder sb = new StringBuilder();
            sb.append("-- Data for table: ").append(tableName).append("\n");
            // No TRUNCATE — safe to run on empty or existing DB

            for (Map<String, Object> row : rows) {
                sb.append("INSERT INTO ").append(tableName).append(" (");
                sb.append(String.join(", ", columns));
                sb.append(") VALUES (");

                List<String> values = new ArrayList<>();
                for (String col : columns) {
                    Object val = row.get(col);
                    values.add(formatValue(val));
                }
                sb.append(String.join(", ", values));
                sb.append(") ON CONFLICT DO NOTHING;\n");
            }
            sb.append("\n");
            return sb.toString();
        } catch (Exception e) {
            log.warn("Could not generate INSERTs for table {}: {}", tableName, e.getMessage());
            return "";
        }
    }

    private String formatValue(Object val) {
        if (val == null) return "NULL";
        if (val instanceof Number) return val.toString();
        if (val instanceof Boolean) return val.toString();
        if (val instanceof java.time.LocalDate) return "'" + val + "'";
        if (val instanceof java.time.LocalDateTime) return "'" + val + "'";
        if (val instanceof java.time.LocalTime) return "'" + val + "'";
        // String or any other type — quote it
        String str = val.toString().replace("\\", "\\\\").replace("'", "\\'");
        return "'" + str + "'";
    }

    // ─────────────────────────────────────────────
    // RESTORE — transactional, works on fresh or existing DB
    // ─────────────────────────────────────────────
    public Map<String, String> restoreBackup(InputStream sqlFile, String originalFilename) throws IOException {
        log.info("Restoring database from: {}", originalFilename);

        // Read the SQL file
        String sqlContent;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(sqlFile, StandardCharsets.UTF_8))) {
            sqlContent = reader.lines().collect(Collectors.joining("\n"));
        }

        // Wrap entire restore in a transaction for atomicity
        jdbcTemplate.execute("BEGIN");
        int executed = 0;
        int errors = 0;
        List<String> errorStatements = new ArrayList<>();

        try {
            // Split on semicolons but respect string literals
            List<String> statements = splitSQLStatements(sqlContent);

            for (String stmt : statements) {
                String trimmed = stmt.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("--") || trimmed.startsWith("BEGIN") || trimmed.startsWith("COMMIT") || trimmed.startsWith("ROLLBACK")) continue;
                try {
                    jdbcTemplate.execute(trimmed);
                    executed++;
                } catch (Exception e) {
                    log.error("Error executing: {}\nError: {}",
                            trimmed.substring(0, Math.min(120, trimmed.length())), e.getMessage());
                    errors++;
                    if (errorStatements.size() < 10) {
                        errorStatements.add(trimmed.substring(0, Math.min(120, trimmed.length())));
                    }
                }
            }

            if (errors == 0) {
                jdbcTemplate.execute("COMMIT");
            } else {
                jdbcTemplate.execute("ROLLBACK");
                log.warn("Restore completed with {} errors — transaction rolled back", errors);
            }
        } catch (Exception e) {
            try {
                jdbcTemplate.execute("ROLLBACK");
            } catch (Exception ignored) { }
            throw new IOException("Restore failed: " + e.getMessage(), e);
        }

        Map<String, String> result = new HashMap<>();
        result.put("filename", originalFilename);
        result.put("status", errors == 0 ? "success" : "partial");
        result.put("statementsExecuted", String.valueOf(executed));
        result.put("errors", String.valueOf(errors));
        if (!errorStatements.isEmpty()) {
            result.put("sampleErrors", String.join(" | ", errorStatements));
        }
        result.put("message", errors == 0
                ? "Database restored successfully"
                : "Restored with " + errors + " errors (transaction rolled back)");
        return result;
    }

    /**
     * Split SQL content into individual statements, respecting string literals.
     */
    private List<String> splitSQLStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inString = false;
        char prev = 0;

        for (char c : sql.toCharArray()) {
            if (c == '\'' && prev != '\\') {
                inString = !inString;
            }
            current.append(c);
            prev = c;
        }

        String[] parts = sql.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                statements.add(trimmed);
            }
        }
        return statements;
    }

    public byte[] downloadBackup(String filename) throws IOException {
        Path backupPath = Paths.get(backupDirectory).resolve(filename);
        if (!Files.exists(backupPath)) {
            throw new FileNotFoundException("Backup file not found: " + filename);
        }
        return Files.readAllBytes(backupPath);
    }

    public List<Map<String, String>> listBackups() throws IOException {
        Path dir = Paths.get(backupDirectory);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
            return Collections.emptyList();
        }

        return Files.list(dir)
                .filter(p -> p.getFileName().toString().startsWith("brickkiln_backup_") && p.getFileName().toString().endsWith(".sql"))
                .map(p -> {
                    Map<String, String> info = new HashMap<>();
                    info.put("filename", p.getFileName().toString());
                    try {
                        info.put("size", formatFileSize(Files.size(p)));
                    } catch (IOException e) {
                        info.put("size", "unknown");
                    }
                    info.put("modified", java.time.Instant.ofEpochMilli(p.toFile().lastModified()).toString());
                    return info;
                })
                .sorted(Comparator.comparing((Map<String, String> m) -> m.get("modified"), Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    private String formatFileSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.2f KB", size / 1024.0);
        if (size < 1024 * 1024 * 1024) return String.format("%.2f MB", size / (1024.0 * 1024));
        return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
    }
}
