package com.pagtuon.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.ApiClient;
import com.pagtuon.ApiClient.Response;
import com.pagtuon.IntegrationTest;
import com.pagtuon.account.service.DemoUsers;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "pagtuon.demo-users.enabled=true")
class DemoUsersTest extends IntegrationTest {

    @Autowired
    DemoUsers demoUsers;

    @Autowired
    JdbcClient jdbc;

    /** The accounts in the README. The admin area has no pages yet, so an admin gets 404 and others 403. */
    @ParameterizedTest
    @CsvSource({
            "learner@pagtuon.test, demo-learner, USER, 403",
            "admin@pagtuon.test, demo-admin, ADMIN, 404"
    })
    void theDocumentedAccountsCanLogIn(String email, String password, String role, int adminAreaStatus) {
        ApiClient client = newClient().fetchCsrf();

        Response response = client.post("/api/auth/login", Map.of("email", email, "password", password));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.json().get("role").asString()).isEqualTo(role);
        assertThat(client.get("/api/admin/anything").status()).isEqualTo(adminAreaStatus);
    }

    @Test
    void startingAgainChangesNothing() {
        demoUsers.run(null);

        assertThat(jdbc.sql("SELECT count(*) FROM users WHERE email LIKE '%@pagtuon.test'")
                .query(Integer.class).single()).isEqualTo(2);
    }
}
