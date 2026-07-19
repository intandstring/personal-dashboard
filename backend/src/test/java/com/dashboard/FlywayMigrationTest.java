package com.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Applies every Flyway migration against a real Postgres and checks the resulting schema. */
@Testcontainers
class FlywayMigrationTest {

    @Container
    private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Test
    void allMigrationsApplyCleanly() throws Exception {
        Flyway flyway = Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration")
                .load();

        var result = flyway.migrate();
        assertThat(result.success).isTrue();
        assertThat(result.migrationsExecuted).isEqualTo(5);

        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            List<String> tables = new ArrayList<>();
            ResultSet rs = conn.getMetaData().getTables(null, "public", "%", new String[]{"TABLE"});
            while (rs.next()) {
                tables.add(rs.getString("TABLE_NAME"));
            }
            assertThat(tables).contains(
                    "dashboard_layout", "workout", "game", "goal", "goal_progress",
                    "workout_type", "game_platform", "game_status", "goal_status",
                    "goal_subtask");

            assertThat(count(conn, "workout_type")).isEqualTo(8);
            assertThat(count(conn, "game_platform")).isEqualTo(5);
            assertThat(count(conn, "game_status")).isEqualTo(4);
            assertThat(count(conn, "goal_status")).isEqualTo(3);
        }
    }

    /** The lookup tables are the source of truth: the FK must reject unknown codes. */
    @Test
    void foreignKeysRejectUnknownLookupCodes() throws Exception {
        Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement st = conn.createStatement()) {

            assertThatThrownBy(() -> st.executeUpdate(
                    "INSERT INTO workout (date, type, duration_minutes) "
                            + "VALUES ('2026-01-01', 'skydiving', 30)"))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("workout_type");

            assertThatThrownBy(() -> st.executeUpdate(
                    "INSERT INTO game (title, platform, status) "
                            + "VALUES ('Some Game', 'DREAMCAST', 'BACKLOG')"))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("game_platform");
        }
    }

    private static int count(Connection conn, String table) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT count(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
