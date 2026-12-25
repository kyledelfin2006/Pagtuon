package com.pagtuon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

class PagtuonApplicationTest extends IntegrationTest {

    @Autowired
    JdbcClient jdbc;

    @Test
    void migrationCreatesTheSixTables() {
        List<String> tables = jdbc.sql("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'
                ORDER BY table_name""").query(String.class).list();

        assertThat(tables).containsExactly(
                "attempts", "hint_usage", "quiz_passes", "scenario_progress", "skills_earned", "users");
    }

    @Test
    void healthIsTheOnlyExposedActuatorEndpoint() {
        assertThat(newClient().get("/actuator/health").json().get("status").asString()).isEqualTo("UP");
        assertThat(newClient().get("/actuator/env").status()).isIn(401, 404);
        assertThat(newClient().get("/actuator/beans").status()).isIn(401, 404);
    }
}
