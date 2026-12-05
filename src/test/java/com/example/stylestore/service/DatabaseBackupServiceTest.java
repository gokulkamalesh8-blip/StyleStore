package com.example.stylestore.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DatabaseBackupService unit tests")
class DatabaseBackupServiceTest {

    @Mock DataSource dataSource;
    @Mock JdbcTemplate jdbcTemplate;
    @Mock SecurityAuditService auditService;

    @TempDir Path tempDir;

    @Test
    @DisplayName("createBackup — creates gzipped SQL dump with real SHA-256 checksum and records audit event")
    void createBackup_writesGzippedSqlAndRecordsAudit() throws Exception {
        Connection conn = mock(Connection.class);
        DatabaseMetaData meta = mock(DatabaseMetaData.class);
        ResultSet tablesRs = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(conn);
        when(conn.getMetaData()).thenReturn(meta);
        when(conn.getCatalog()).thenReturn("style_store_db");
        when(meta.getTables(eq("style_store_db"), isNull(), eq("%"), any())).thenReturn(tablesRs);
        when(tablesRs.next()).thenReturn(false);

        DatabaseBackupService service = new DatabaseBackupService(dataSource, jdbcTemplate, auditService);
        ReflectionTestUtils.setField(service, "datasourceUrl", "jdbc:invalid://unsupported");
        ReflectionTestUtils.setField(service, "backupDirPath", tempDir.toString());
        ReflectionTestUtils.setField(service, "retainDays", 14);

        Map<String, Object> result = service.createBackup("admin@stylestore.com");

        assertThat(result.get("status")).isEqualTo("SUCCESS");
        assertThat(result.get("method")).isEqualTo("jdbc-sql-dump");
        assertThat(String.valueOf(result.get("checksum"))).startsWith("SHA256:");
        assertThat((Long) result.get("sizeBytes")).isGreaterThan(0L);

        Path created = Path.of(String.valueOf(result.get("backupFile")));
        assertThat(Files.exists(created)).isTrue();

        List<Map<String, Object>> backups = service.listRecentBackups();
        assertThat(backups).hasSize(1);

        verify(auditService).recordEvent(
                eq("DATABASE_BACKUP"),
                eq("admin@stylestore.com"),
                eq("ROLE_ADMIN"),
                anyString(),
                eq("/api/admin/security/backup"),
                eq("POST"),
                eq(200),
                contains("jdbc-sql-dump")
        );
    }
}
