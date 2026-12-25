package com.pagtuon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * Runs the whole application on a real port with a real PostgreSQL and the content in src/test/resources.
 * Subclasses share one running context.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "pagtuon.content.path=src/test/resources/content",
                // A developer's .env may turn these on.
                "pagtuon.demo-users.enabled=false"
        })
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "correct horse";

    @LocalServerPort
    private int port;

    /** A new browser: no cookies, and its own IP address so rate limits do not leak between tests. */
    protected ApiClient newClient() {
        return new ApiClient(port);
    }

    protected static String newEmail() {
        return "learner-" + UUID.randomUUID() + "@example.com";
    }

    /** Registers a new user and logs in. */
    protected ApiClient newLearner() {
        return logIn(newClient(), register(newClient(), newEmail()));
    }

    protected static String register(ApiClient client, String email) {
        ApiClient.Response response = client.fetchCsrf().post("/api/auth/register",
                Map.of("email", email, "password", PASSWORD, "displayName", "Learner"));
        assertThat(response.status()).isEqualTo(200);
        return email;
    }

    protected static ApiClient logIn(ApiClient client, String email) {
        ApiClient.Response response =
                client.fetchCsrf().post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        assertThat(response.status()).isEqualTo(200);
        return client.fetchCsrf();
    }
}
