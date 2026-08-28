package com.example.aiproject;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

class FlywayMigrationTest {

    @Test
    void migratesCoreTablesInTemporarySqliteDatabase() throws Exception {
        var database = Files.createTempFile("ai-project-generator-", ".db");
        var url = "jdbc:sqlite:" + database;

        Flyway.configure()
                .dataSource(url, null, null)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (var connection = DriverManager.getConnection(url);
             var statement = connection.createStatement();
             var result = statement.executeQuery("select count(*) from projects")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isZero();
        }
        Files.deleteIfExists(database);
    }
}
