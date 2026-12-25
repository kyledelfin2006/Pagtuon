package com.pagtuon;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.ApiClient.Response;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/** The "Done when" list of the build spec, played over HTTP with the real content. */
@TestPropertySource(properties = "pagtuon.content.path=../content")
class AcceptanceTest extends IntegrationTest {

    @Test
    void aNewUserFinishesScenarioOneWithThreeHintsAndFiftyXp() {
        ApiClient learner = newLearner();

        assertThat(answer(learner, "diagnose", "choiceId", "b").json().get("nextStepId").asString())
                .isEqualTo("spot");
        assertThat(answer(learner, "spot", "line", 4).code()).isEqualTo("LESSON_REQUIRED");
        assertThat(learner.post("/api/lessons/http-status-codes/quiz",
                Map.of("answers", Map.of("q1", 1, "q2", 2, "q3", 0))).json().get("passed").asBoolean()).isTrue();
        assertThat(answer(learner, "spot", "line", 4).json().get("correct").asBoolean()).isTrue();
        for (int cost : List.of(10, 15, 25)) {
            JsonNode hint = learner.post("/api/scenarios/backend-001/hints", Map.of("stepId", "fix")).json();
            assertThat(hint.get("cost").asInt()).isEqualTo(cost);
        }
        answer(learner, "fix", "choiceId", "b");
        assertThat(answer(learner, "transfer", "choiceId", "b").json().get("xpEarned").asInt()).isEqualTo(50);
        assertThat(answer(learner, "transfer", "choiceId", "b").status()).isEqualTo(409);

        JsonNode progress = learner.get("/api/me/progress").json();
        assertThat(progress.get("totalXp").asInt()).isEqualTo(50);
        assertThat(progress.get("level").asInt()).isEqualTo(1);
        assertThat(progress.get("completedScenarios").get(0).get("title").asString())
                .isEqualTo("Something went wrong");
        assertThat(progress.get("skills").get(0).asString()).isEqualTo("Can return useful API errors");
        assertThat(newLearner().get("/api/me/progress").json().get("totalXp").asInt()).isZero();
    }

    @Test
    void everythingExceptLogInNeedsASignedInUser() {
        ApiClient visitor = newClient().fetchCsrf();

        for (String path : List.of("/api/tracks/backend", "/api/scenarios/backend-001", "/api/lessons",
                "/api/lessons/http-status-codes", "/api/me/progress", "/api/anything")) {
            assertThat(visitor.get(path).status()).as(path).isEqualTo(401);
        }
        for (String path : List.of("/api/scenarios/backend-001/answers", "/api/scenarios/backend-001/hints",
                "/api/lessons/http-status-codes/quiz", "/api/auth/logout")) {
            assertThat(visitor.post(path, Map.of()).status()).as(path).isEqualTo(401);
        }
    }

    private static Response answer(ApiClient learner, String stepId, String field, Object value) {
        return learner.post("/api/scenarios/backend-001/answers", Map.of("stepId", stepId, field, value));
    }
}
