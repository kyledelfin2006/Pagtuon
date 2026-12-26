package com.pagtuon.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.ApiClient;
import com.pagtuon.ApiClient.Response;
import com.pagtuon.IntegrationTest;
import java.net.http.HttpRequest.BodyPublishers;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;

@ExtendWith(OutputCaptureExtension.class)
class AccountTest extends IntegrationTest {

    /** Any address that needs a signed-in user. It does not exist, so a signed-in user gets 404. */
    private static final String PROTECTED = "/api/nothing-here";

    @Autowired
    JdbcClient jdbc;

    @Test
    void registerLogInAndLogOut() {
        ApiClient client = newClient().fetchCsrf();
        String email = newEmail();

        Response registered = client.post("/api/auth/register",
                Map.of("email", email.toUpperCase(), "password", PASSWORD, "displayName", " Juan "));
        assertThat(registered.status()).isEqualTo(200);
        assertThat(registered.json().get("email").asString()).isEqualTo(email);
        assertThat(registered.json().get("displayName").asString()).isEqualTo("Juan");
        assertThat(registered.json().get("role").asString()).isEqualTo("USER");
        assertThat(registered.body()).doesNotContainIgnoringCase("password");
        assertThat(client.get(PROTECTED).code()).as("registering does not log in").isEqualTo("UNAUTHENTICATED");

        logIn(client, email);
        assertThat(client.get(PROTECTED).status()).isEqualTo(404);

        assertThat(client.post("/api/auth/logout", Map.of()).status()).isEqualTo(204);
        assertThat(client.get(PROTECTED).status()).isEqualTo(401);
    }

    @Test
    void aUserSeesOnlyTheirOwnProfile() {
        assertThat(newClient().get("/api/me").status()).isEqualTo(401);
        register(newClient(), newEmail());
        String email = register(newClient(), newEmail());

        Response profile = logIn(newClient(), email).get("/api/me");

        assertThat(profile.status()).isEqualTo(200);
        assertThat(profile.json().propertyNames())
                .containsExactlyInAnyOrder("displayName", "email", "role", "createdAt");
        assertThat(profile.json().get("email").asString()).isEqualTo(email);
        assertThat(profile.json().get("createdAt").asString()).isNotBlank();
    }

    @Test
    void passwordsAreStoredAsBcryptHashes() {
        String email = register(newClient(), newEmail());

        assertThat(jdbc.sql("SELECT password_hash FROM users WHERE email = ?").param(email)
                .query(String.class).single()).startsWith("$2a$12$");
    }

    @Test
    void anEmailCanBeUsedOnce() {
        String email = register(newClient(), newEmail());

        Response second = newClient().fetchCsrf().post("/api/auth/register",
                Map.of("email", email, "password", PASSWORD, "displayName", "Other"));

        assertThat(second.status()).isEqualTo(409);
        assertThat(second.code()).isEqualTo("EMAIL_TAKEN");
    }

    @ParameterizedTest
    @CsvSource({
            "not-an-email, long enough, Juan",
            "a@example.com, 1234567, Juan",
            "a@example.com, long enough, ' '",
            "a@example.com, long enough, 123456789012345678901234567890123456789012345678901"
    })
    void invalidRegistrationsAreRefused(String email, String password, String displayName) {
        Response response = newClient().fetchCsrf().post("/api/auth/register",
                Map.of("email", email, "password", password, "displayName", displayName));

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.code()).isEqualTo("INVALID_REQUEST");
    }

    @Test
    void passwordsBeyondTheBcryptLimitAndControlCharactersAreRefused() {
        ApiClient client = newClient().fetchCsrf();

        assertThat(client.post("/api/auth/register", Map.of(
                "email", newEmail(), "password", "é".repeat(40), "displayName", "Juan")).status()).isEqualTo(400);
        assertThat(client.post("/api/auth/register", Map.of(
                "email", newEmail(), "password", PASSWORD, "displayName", "Ju\nan")).status()).isEqualTo(400);
    }

    @Test
    void nobodyCanRegisterAsAdmin() {
        String email = newEmail();
        Response response = newClient().fetchCsrf().post("/api/auth/register",
                Map.of("email", email, "password", PASSWORD, "displayName", "Eve", "role", "ADMIN"));

        assertThat(response.json().get("role").asString()).isEqualTo("USER");
        assertThat(logIn(newClient(), email).get("/api/admin/anything").status()).isEqualTo(403);
    }

    @Test
    void adminsReachTheAdminArea() {
        String email = register(newClient(), newEmail());
        jdbc.sql("UPDATE users SET role = 'ADMIN' WHERE email = ?").param(email).update();

        assertThat(logIn(newClient(), email).get("/api/admin/anything").status()).isEqualTo(404);
    }

    @Test
    void demoUsersDoNotExistWhenTurnedOff() {
        assertThat(jdbc.sql("SELECT count(*) FROM users WHERE email LIKE '%@pagtuon.test'")
                .query(Integer.class).single()).isZero();
    }

    @Test
    void unknownEmailAndWrongPasswordLookTheSame() {
        String email = register(newClient(), newEmail());
        ApiClient client = newClient().fetchCsrf();

        Response wrongPassword = client.post("/api/auth/login", Map.of("email", email, "password", "wrong"));
        Response unknownEmail = client.post("/api/auth/login", Map.of("email", newEmail(), "password", "wrong"));

        assertThat(wrongPassword.status()).isEqualTo(401);
        assertThat(unknownEmail.status()).isEqualTo(401);
        assertThat(unknownEmail.body()).isEqualTo(wrongPassword.body());
    }

    @Test
    void sqlInTheEmailIsTreatedAsText() {
        Response response = newClient().fetchCsrf().post("/api/auth/login",
                Map.of("email", "' OR '1'='1' --", "password", "' OR '1'='1"));

        assertThat(response.status()).isEqualTo(401);
    }

    @Test
    void postsNeedACurrentCsrfToken() {
        String email = register(newClient(), newEmail());

        Response withoutToken = newClient().post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        assertThat(withoutToken.status()).isEqualTo(403);
        assertThat(withoutToken.code()).isEqualTo("CSRF_INVALID");

        // Logging in replaces the token, so the one from before stops working.
        ApiClient client = newClient().fetchCsrf();
        client.post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        assertThat(client.post("/api/auth/logout", Map.of()).code()).isEqualTo("CSRF_INVALID");
    }

    @Test
    void loggingInChangesTheSessionId() {
        String email = register(newClient(), newEmail());
        ApiClient client = newClient().fetchCsrf();
        String before = client.cookies().get("JSESSIONID");

        client.post("/api/auth/login", Map.of("email", email, "password", PASSWORD));

        assertThat(before).isNotNull();
        assertThat(client.cookies().get("JSESSIONID")).isNotNull().isNotEqualTo(before);
    }

    @Test
    void theSessionCookieIsProtected() {
        Response response = newClient().get("/api/auth/csrf");

        assertThat(response.setCookies()).singleElement().satisfies(cookie ->
                assertThat(cookie).startsWith("JSESSIONID=").contains("HttpOnly", "Secure", "SameSite=Lax"));
    }

    @Test
    void responsesCarrySecurityHeaders() {
        Response response = newClient().get("/api/auth/csrf");

        assertThat(response.header("Content-Security-Policy")).contains("default-src 'none'");
        assertThat(response.header("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.header("X-Frame-Options")).isEqualTo("DENY");
        assertThat(response.header("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(response.header("Permissions-Policy")).contains("camera=()");
        assertThat(response.header("Cache-Control")).contains("no-store");
        assertThat(response.header("Access-Control-Allow-Origin")).isNull();
    }

    @Test
    void loginsAreLimitedPerAddress() {
        ApiClient client = newClient().fetchCsrf();
        for (int i = 0; i < 10; i++) {
            assertThat(client.post("/api/auth/login", Map.of("email", newEmail(), "password", "wrong")).status())
                    .isEqualTo(401);
        }

        Response eleventh = client.post("/api/auth/login", Map.of("email", newEmail(), "password", "wrong"));

        assertThat(eleventh.status()).isEqualTo(429);
        assertThat(eleventh.code()).isEqualTo("RATE_LIMITED");
        assertThat(eleventh.header("Retry-After")).isEqualTo("60");
        assertThat(newClient().fetchCsrf().post("/api/auth/login",
                Map.of("email", newEmail(), "password", "wrong")).status()).as("another address").isEqualTo(401);
    }

    @Test
    void registrationsAreLimitedPerAddress() {
        ApiClient client = newClient();
        for (int i = 0; i < 5; i++) {
            register(client, newEmail());
        }

        assertThat(client.post("/api/auth/register",
                Map.of("email", newEmail(), "password", PASSWORD, "displayName", "Six")).status()).isEqualTo(429);
    }

    @Test
    void failedLoginsAreLimitedPerAccountAcrossAddresses() {
        String email = register(newClient(), newEmail());
        for (int i = 0; i < 10; i++) {
            newClient().fetchCsrf().post("/api/auth/login", Map.of("email", email, "password", "wrong"));
        }

        Response correct = newClient().fetchCsrf()
                .post("/api/auth/login", Map.of("email", email, "password", PASSWORD));

        assertThat(correct.status()).isEqualTo(429);
    }

    @Test
    void largeAndUnsizedBodiesAreRefused() {
        ApiClient client = newClient().fetchCsrf();

        assertThat(client.post("/api/auth/login",
                Map.of("email", "a".repeat(70_000), "password", "x")).status()).isEqualTo(413);
        assertThat(client.send(client.request("/api/auth/login").POST(
                BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(new byte[10])))).status()).isEqualTo(411);
    }

    @Test
    void secretsAreNotLogged(CapturedOutput output) {
        String email = newEmail();
        ApiClient client = newClient();
        register(client, email);
        client.post("/api/auth/register", Map.of("email", email, "password", PASSWORD, "displayName", "Again"));
        client.post("/api/auth/register", Map.of("email", email, "password", "hunter2", "displayName", "Short"));
        client.post("/api/auth/login", Map.of("email", email, "password", "wrong-password"));
        logIn(client, email);

        assertThat(output).contains("Login succeeded", "Login failed");
        assertThat(output.getAll()).doesNotContain(
                List.of(email, PASSWORD, "hunter2", "wrong-password", client.cookies().get("JSESSIONID")));
    }
}
