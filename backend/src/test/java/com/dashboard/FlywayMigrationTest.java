package com.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
        assertThat(result.migrationsExecuted).isEqualTo(11);

        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            List<String> tables = new ArrayList<>();
            ResultSet rs = conn.getMetaData().getTables(null, "public", "%", new String[]{"TABLE"});
            while (rs.next()) {
                tables.add(rs.getString("TABLE_NAME"));
            }
            assertThat(tables).contains(
                    "dashboard_layout", "dashboard_pane", "workout", "game", "goal",
                    "goal_progress", "workout_type", "game_platform", "game_status", "goal_status",
                    "goal_subtask", "journal_entry", "budget_category", "budget_entry",
                    "planner_category", "planner_event", "link", "tag", "link_tag");

            // One pane is seeded so existing widgets have a home after backfill.
            assertThat(count(conn, "dashboard_pane")).isEqualTo(1);
            assertThat(count(conn, "workout_type")).isEqualTo(8);
            assertThat(count(conn, "game_platform")).isEqualTo(5);
            assertThat(count(conn, "game_status")).isEqualTo(4);
            assertThat(count(conn, "goal_status")).isEqualTo(3);
            assertThat(count(conn, "budget_category")).isEqualTo(8);
            assertThat(count(conn, "planner_category")).isEqualTo(5);

            // Exactly the two "ended" statuses name an end date; the rest have none.
            assertThat(endDateLabels(conn)).containsExactlyInAnyOrderEntriesOf(Map.of(
                    "PLAYING", "", "BACKLOG", "", "FINISHED", "Finished", "DROPPED", "Dropped"));
        }
    }

    /** Reads game_status end-date labels, using "" for the NULL (no end date) case. */
    private Map<String, String> endDateLabels(Connection conn) throws Exception {
        Map<String, String> labels = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("select code, end_date_label from game_status")) {
            while (rs.next()) {
                String label = rs.getString("end_date_label");
                labels.put(rs.getString("code"), label == null ? "" : label);
            }
        }
        return labels;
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
