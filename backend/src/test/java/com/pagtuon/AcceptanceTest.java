package com.pagtuon;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.ApiClient.Response;
import com.pagtuon.content.domain.ChoiceStep;
import com.pagtuon.content.domain.OrderStepsStep;
import com.pagtuon.content.domain.QuizQuestion;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.domain.SpotBugStep;
import com.pagtuon.content.domain.Step;
import com.pagtuon.content.service.ContentCatalog;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/** The "Done when" list of the build spec, played over HTTP with the real content. */
@TestPropertySource(properties = "pagtuon.content.path=../content")
class AcceptanceTest extends IntegrationTest {

    @Autowired
    private ContentCatalog catalog;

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
        answer(learner, "message", "choiceId", "c");
        answer(learner, "unexpected", "choiceId", "c");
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

    /** Plays the content files themselves, so a new scenario is covered without a change here. */
    @Test
    void theScenariosUnlockInOrderAndCanAllBeFinished() {
        ApiClient learner = newLearner();

        for (Scenario scenario : catalog.scenarios()) {
            catalog.previousOf(scenario).ifPresent(previous -> assertThat(
                    newLearner().get("/api/scenarios/" + scenario.id()).status()).as(scenario.id()).isEqualTo(403));
            Response last = null;
            for (String id = scenario.start(); id != null; id = scenario.steps().get(id).next()) {
                if (id.equals(scenario.firstStepAfterLesson())) {
                    passQuickCheck(learner, scenario.lessonId());
                }
                last = answerCorrectly(learner, scenario.id(), id, scenario.steps().get(id));
                assertThat(last.json().get("correct").asBoolean()).as(scenario.id() + " " + id).isTrue();
            }
            assertThat(last.json().get("xpEarned").asInt()).as(scenario.id()).isEqualTo(100);
        }

        assertThat(learner.get("/api/me/progress").json().get("skills")).hasSameSizeAs(catalog.scenarios());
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

    private static Response answerCorrectly(ApiClient learner, String scenario, String stepId, Step step) {
        return switch (step) {
            case ChoiceStep choice -> answer(learner, scenario, stepId, "choiceId", choice.choices().stream()
                    .filter(ChoiceStep.Choice::correct).findFirst().orElseThrow().id());
            case SpotBugStep spotBug -> answer(learner, scenario, stepId, "line", spotBug.correctLine());
            case OrderStepsStep order -> answer(learner, scenario, stepId, "order", order.correctOrder());
        };
    }

    private void passQuickCheck(ApiClient learner, String lessonId) {
        Map<String, Integer> answers = catalog.lesson(lessonId).quickCheck().stream()
                .collect(Collectors.toMap(QuizQuestion::id, QuizQuestion::answer));
        assertThat(learner.post("/api/lessons/" + lessonId + "/quiz", Map.of("answers", answers))
                .json().get("passed").asBoolean()).as(lessonId).isTrue();
    }
}
