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
    void theScenariosUnlockInOrderAndCanAllBeFinished() {
        ApiClient learner = newLearner();
        assertThat(answer(learner, "backend-002", "diagnose", "choiceId", "c").status()).isEqualTo(403);

        answer(learner, "diagnose", "choiceId", "b");
        pass(learner, "http-status-codes", Map.of("q1", 1, "q2", 2, "q3", 0));
        answer(learner, "spot", "line", 4);
        answer(learner, "fix", "choiceId", "b");
        assertThat(answer(learner, "transfer", "choiceId", "b").json().get("xpEarned").asInt()).isEqualTo(100);

        answer(learner, "backend-002", "diagnose", "choiceId", "c");
        pass(learner, "statelessness", Map.of("q1", 1, "q2", 0, "q3", 2, "q4", 0));
        answer(learner, "backend-002", "spot", "line", 2);
        answer(learner, "backend-002", "fix", "choiceId", "b");
        assertThat(answer(learner, "backend-002", "transfer", "choiceId", "b").json().get("xpEarned").asInt())
                .isEqualTo(100);

        answer(learner, "backend-003", "diagnose", "choiceId", "c");
        pass(learner, "idempotency", Map.of("q1", 2, "q2", 0, "q3", 1, "q4", 0));
        answer(learner, "backend-003", "spot", "line", 5);
        assertThat(answer(learner, "backend-003", "fix", "order", List.of("charge", "claim", "stop", "result"))
                .json().get("correct").asBoolean()).isFalse();
        answer(learner, "backend-003", "fix", "order", List.of("claim", "stop", "charge", "result"));
        assertThat(answer(learner, "backend-003", "transfer", "choiceId", "c").json().get("xpEarned").asInt())
                .isEqualTo(100);

        pass(learner, "resource-oriented-design", Map.of("q1", 1, "q2", 0, "q3", 2, "q4", 0));
        assertThat(learner.get("/api/me/progress").json().get("skills")).hasSize(3);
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
        return answer(learner, "backend-001", stepId, field, value);
    }

    private static Response answer(ApiClient learner, String scenario, String stepId, String field, Object value) {
        return learner.post("/api/scenarios/" + scenario + "/answers", Map.of("stepId", stepId, field, value));
    }

    private static void pass(ApiClient learner, String lesson, Map<String, Integer> answers) {
        assertThat(learner.post("/api/lessons/" + lesson + "/quiz", Map.of("answers", answers))
                .json().get("passed").asBoolean()).as(lesson).isTrue();
    }
}
