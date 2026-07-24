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
        assertThat(result.migrationsExecuted).isEqualTo(17);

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
                    "planner_category", "planner_event", "link", "tag", "link_tag",
                    "watch_status", "watch_item");

            // One pane is seeded so existing widgets have a home after backfill.
            assertThat(count(conn, "dashboard_pane")).isEqualTo(1);
            assertThat(count(conn, "workout_type")).isEqualTo(8);
            assertThat(count(conn, "game_platform")).isEqualTo(5);
            assertThat(count(conn, "game_status")).isEqualTo(4);
            assertThat(count(conn, "goal_status")).isEqualTo(3);
            assertThat(count(conn, "budget_category")).isEqualTo(8);
            assertThat(count(conn, "planner_category")).isEqualTo(5);
            assertThat(count(conn, "watch_status")).isEqualTo(4);

            // Exactly the two "ended" statuses name an end date; the rest have none.
            assertThat(endDateLabels(conn, "game_status")).containsExactlyInAnyOrderEntriesOf(Map.of(
                    "PLAYING", "", "BACKLOG", "", "FINISHED", "Finished", "DROPPED", "Dropped"));
            // Watch statuses follow the same rule, with their own vocabulary.
            assertThat(endDateLabels(conn, "watch_status")).containsExactlyInAnyOrderEntriesOf(
                    Map.of("WATCHING", "", "WATCHLIST", "",
                            "FINISHED", "Finished", "DROPPED", "Dropped"));

            // Every platform we can map to IGDB carries its slug; the mapping is
            // data so search can pre-select a platform without a code change.
            assertThat(igdbSlugs(conn)).containsExactlyInAnyOrderEntriesOf(Map.of(
                    "PC", "win", "PS5", "ps5", "XBOX", "series-x-s",
                    "SWITCH_2", "switch-2", "QUEST_3", "meta-quest-3"));

            // The enrichment columns (V14/V15/V16) landed on their tables.
            assertThat(columns(conn, "watch_item"))
                    .contains("tmdb_rating", "season_episode_counts", "series_ended");
            assertThat(columns(conn, "game"))
                    .contains("igdb_rating", "developer", "hours_to_beat");

            // Only the backlog has no start date (V17): a game you haven't
            // started has no "Started" to record.
            assertThat(tracksStarted(conn)).containsExactlyInAnyOrderEntriesOf(Map.of(
                    "PLAYING", true, "FINISHED", true, "DROPPED", true, "BACKLOG", false));
        }
    }

    /** The column names present on a table. */
    private List<String> columns(Connection conn, String table) throws SQLException {
        List<String> names = new ArrayList<>();
        try (ResultSet rs = conn.getMetaData().getColumns(null, "public", table, "%")) {
            while (rs.next()) {
                names.add(rs.getString("COLUMN_NAME"));
            }
        }
        return names;
    }

    /** Reads a status table's end-date labels, using "" for the NULL (no end date) case. */
    private Map<String, Boolean> tracksStarted(Connection conn) throws Exception {
        Map<String, Boolean> flags = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("select code, tracks_started from game_status")) {
            while (rs.next()) {
                flags.put(rs.getString("code"), rs.getBoolean("tracks_started"));
            }
        }
        return flags;
    }

    private Map<String, String> endDateLabels(Connection conn, String table) throws Exception {
        Map<String, String> labels = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("select code, end_date_label from " + table)) {
            while (rs.next()) {
                String label = rs.getString("end_date_label");
                labels.put(rs.getString("code"), label == null ? "" : label);
            }
        }
        return labels;
    }

    /** Reads the platform → IGDB slug mapping, skipping rows with no slug. */
    private Map<String, String> igdbSlugs(Connection conn) throws Exception {
        Map<String, String> slugs = new HashMap<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "select code, igdb_slug from game_platform where igdb_slug is not null")) {
            while (rs.next()) {
                slugs.put(rs.getString("code"), rs.getString("igdb_slug"));
            }
        }
        return slugs;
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
