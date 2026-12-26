package com.pagtuon.progress;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.ApiClient;
import com.pagtuon.ApiClient.Response;
import com.pagtuon.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class LessonTest extends IntegrationTest {

    private static final Map<String, Object> RIGHT = Map.of("answers", Map.of("q1", 1, "q2", 0));

    @Test
    void lessonsAreGroupedByModule() {
        JsonNode modules = newLearner().get("/api/lessons").json();

        assertThat(modules.findValuesAsString("module")).containsExactly("module-one", "module-two");
        assertThat(modules.get(0).get("lessons").get(0).get("title").asString()).isEqualTo("First lesson");
    }

    @Test
    void aLessonHasMarkdownAndQuestions() {
        JsonNode lesson = newLearner().get("/api/lessons/first-lesson").json();

        assertThat(lesson.get("markdown").asString()).startsWith("# First lesson");
        assertThat(lesson.get("quickCheck").findValuesAsString("id")).containsExactly("q1", "q2");
        assertThat(lesson.get("passed").asBoolean()).isFalse();
    }

    @Test
    void theQuickCheckCanBeRetriedUntilItIsPassed() {
        ApiClient learner = newLearner();

        JsonNode failed = quiz(learner, Map.of("answers", Map.of("q1", 0, "q2", 0))).json();
        assertThat(failed.get("passed").asBoolean()).isFalse();
        assertThat(failed.get("wrongQuestionIds").get(0).asString()).isEqualTo("q1");
        assertThat(failed.get("wrongQuestionIds").size()).isEqualTo(1);
        assertThat(failed.has("explanations")).isFalse();
        assertThat(learner.get("/api/lessons/first-lesson").json().get("passed").asBoolean()).isFalse();

        JsonNode passed = quiz(learner, RIGHT).json();
        assertThat(passed.get("passed").asBoolean()).isTrue();
        assertThat(passed.get("explanations").get("q1").asString()).isEqualTo("SECRET explanation q1");
        assertThat(quiz(learner, RIGHT).status()).as("passing again").isEqualTo(200);
        assertThat(learner.get("/api/lessons/first-lesson").json().get("passed").asBoolean()).isTrue();
        assertThat(newLearner().get("/api/lessons/first-lesson").json().get("passed").asBoolean())
                .as("another user").isFalse();
    }

    @Test
    void incompleteOrUnknownAnswersAreRefused() {
        ApiClient learner = newLearner();

        assertThat(quiz(learner, Map.of("answers", Map.of("q1", 1))).code()).isEqualTo("INVALID_ANSWER");
        assertThat(quiz(learner, Map.of("answers", Map.of("q1", 1, "q3", 0))).code()).isEqualTo("INVALID_ANSWER");
        assertThat(quiz(learner, Map.of("answers", Map.of("q1", 1, "q2", 9))).code()).isEqualTo("INVALID_ANSWER");
        assertThat(quiz(learner, Map.of()).code()).isEqualTo("INVALID_REQUEST");
        assertThat(learner.get("/api/lessons/nope").code()).isEqualTo("LESSON_NOT_FOUND");
        assertThat(learner.post("/api/lessons/nope/quiz", RIGHT).status()).isEqualTo(404);
    }

    private static Response quiz(ApiClient learner, Object body) {
        return learner.post("/api/lessons/first-lesson/quiz", body);
    }
}
