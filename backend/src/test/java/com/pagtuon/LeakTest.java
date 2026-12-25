package com.pagtuon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Reads the raw text of every response a learner can get before answering. All feedback and hints in the test
 * content contain the word SECRET, so any leak shows up whatever field it is in.
 */
class LeakTest extends IntegrationTest {

    @Test
    void nothingSecretIsSentBeforeItIsEarned() {
        ApiClient learner = newLearner();

        assertNothingSecret(learner);
        assertThat(learner.post("/api/scenarios/first/answers", Map.of("stepId", "pick", "choiceId", "a")).body())
                .contains("SECRET feedback pick a").doesNotContain("SECRET feedback pick b", "SECRET hint");
        assertNothingSecret(learner);

        learner.post("/api/scenarios/first/answers", Map.of("stepId", "pick", "choiceId", "b"));
        assertNothingSecret(learner);
        assertThat(learner.post("/api/lessons/first-lesson/quiz",
                Map.of("answers", Map.of("q1", 0, "q2", 1))).body())
                .isEqualTo("{\"passed\":false,\"wrongQuestionIds\":[\"q1\",\"q2\"]}");
        learner.post("/api/lessons/first-lesson/quiz", Map.of("answers", Map.of("q1", 1, "q2", 0)));
        assertNothingSecret(learner);

        learner.post("/api/scenarios/first/answers", Map.of("stepId", "spot", "line", 2));
        assertNothingSecret(learner);
        learner.post("/api/scenarios/first/answers",
                Map.of("stepId", "sort", "order", List.of("w", "x", "y", "z")));
        assertNothingSecret(learner);
    }

    @Test
    void onlyTheRequestedHintIsSent() {
        ApiClient learner = newLearner();
        learner.post("/api/scenarios/first/hints", Map.of("stepId", "pick"));

        assertThat(learner.get("/api/scenarios/first").body())
                .contains("SECRET hint pick 1").doesNotContain("SECRET hint pick 2", "SECRET hint pick 3", "spot 1");
    }

    private static void assertNothingSecret(ApiClient learner) {
        for (String path : List.of("/api/tracks/backend", "/api/scenarios/first", "/api/lessons",
                "/api/lessons/first-lesson", "/api/me/progress")) {
            assertThat(learner.get(path).body()).as(path).isNotEmpty()
                    .doesNotContain("SECRET", "\"correct", "\"answer", "\"feedback", "\"hints\"");
        }
    }
}
