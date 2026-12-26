package com.pagtuon.scenario;

import static org.assertj.core.api.Assertions.assertThat;

import com.pagtuon.ApiClient;
import com.pagtuon.ApiClient.Response;
import com.pagtuon.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Plays the scenarios in src/test/resources/content. */
class ScenarioTest extends IntegrationTest {

    private static final List<String> SORTED = List.of("w", "x", "y", "z");

    @Autowired
    JdbcClient jdbc;

    private ApiClient learner;
    private long userId;

    @BeforeEach
    void logIn() {
        String email = register(newClient(), newEmail());
        learner = logIn(newClient(), email);
        userId = jdbc.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
    }

    @Test
    void aFullPlaythroughEarnsAHundredXpAndUnlocksTheNextScenario() {
        assertThat(statuses(learner)).containsExactly("open", "locked");
        assertThat(view().get("currentStep").get("id").asString()).isEqualTo("pick");
        assertStepNumber(1);

        Response wrong = answer("pick", "choiceId", "a");
        assertResult(wrong, false, "SECRET feedback pick a", null, "pick");
        assertResult(answer("pick", "choiceId", "b"), true, "SECRET feedback pick b", null, "spot");
        assertStepNumber(2);
        passLesson("first-lesson");
        assertResult(answer("spot", "line", 1), false, "SECRET feedback spot wrong", null, "spot");
        assertResult(answer("spot", "line", 2), true, "SECRET feedback spot right", null, "sort");
        assertResult(answer("sort", "order", List.of("z", "y", "x", "w")), false,
                "SECRET feedback sort wrong", null, "sort");
        assertResult(answer("sort", "order", SORTED), true, "SECRET feedback sort right", 100, null);

        assertThat(statuses(learner)).containsExactly("done", "open");
        assertThat(jdbc.sql("SELECT skill FROM skills_earned WHERE user_id = ?").param(userId)
                .query(String.class).list()).containsExactly("Skill one");
        assertThat(jdbc.sql("SELECT answer_json ->> 'choiceId' FROM attempts WHERE user_id = ? ORDER BY id LIMIT 1")
                .param(userId).query(String.class).single()).isEqualTo("a");
    }

    @Test
    void theListShowsTheFirstMessageOfEachScenario() {
        JsonNode first = learner.get("/api/tracks/backend").json().get("scenarios").get(0);
        assertThat(first.get("opening").get("from").asString()).isEqualTo("Ana");
        assertThat(first.get("opening").get("text").asString()).isEqualTo("Said to everyone");
    }

    @Test
    void threeHintsOnOneStepLeaveFiftyXp() {
        assertHint(hint("pick"), 1, "Ben", "SECRET hint pick 1", 10);
        assertHint(hint("pick"), 2, "Ben", "SECRET hint pick 2", 15);
        assertHint(hint("pick"), 3, "Ana", "SECRET hint pick 3", 25);
        assertThat(hint("pick").code()).isEqualTo("NO_MORE_HINTS");
        assertThat(view().get("currentStep").get("nextHint").isNull()).isTrue();

        assertThat(finishFrom("pick").json().get("xpEarned").asInt()).isEqualTo(50);
    }

    @Test
    void moreHintsNeverGoBelowFiftyXp() {
        for (int i = 0; i < 3; i++) {
            hint("pick");
        }
        answer("pick", "choiceId", "b");
        passLesson("first-lesson");
        hint("spot");

        assertThat(finishFrom("spot").json().get("xpEarned").asInt()).isEqualTo(50);
    }

    @Test
    void aHintIsSuggestedAfterTwoWrongAnswers() {
        JsonNode before = view().get("currentStep");
        assertThat(before.get("suggestHint").asBoolean()).isFalse();
        assertThat(before.get("nextHint").get("from").asString()).isEqualTo("Ben");
        assertThat(before.get("nextHint").get("cost").asInt()).isEqualTo(10);

        answer("pick", "choiceId", "a");
        assertThat(view().get("currentStep").get("suggestHint").asBoolean()).isFalse();
        answer("pick", "choiceId", "a");
        assertThat(view().get("currentStep").get("suggestHint").asBoolean()).isTrue();
    }

    @Test
    void messagesHaveAChannelAndHintsStayInTheHistory() {
        hint("pick");
        answer("pick", "choiceId", "b");
        passLesson("first-lesson");
        hint("spot");

        JsonNode view = view();

        assertThat(view.get("messages").findValuesAsString("channel")).containsExactly("group", "direct");
        assertThat(view.get("revealedHints").findValuesAsString("text"))
                .containsExactly("SECRET hint pick 1", "SECRET hint spot 1");
    }

    @Test
    void theLessonMustBePassedBeforeTheNextStep() {
        answer("pick", "choiceId", "b");

        JsonNode view = view();
        assertThat(view.get("currentStep").isNull()).isTrue();
        assertThat(view.get("requiredLessonId").asString()).isEqualTo("first-lesson");
        assertError(answer("spot", "line", 2), 409, "LESSON_REQUIRED");
        assertError(hint("spot"), 409, "LESSON_REQUIRED");

        passLesson("first-lesson");
        assertThat(view().get("currentStep").get("id").asString()).isEqualTo("spot");
        assertThat(view().get("requiredLessonId").isNull()).isTrue();
    }

    @Test
    void aReplayEarnsNothingAndItsHintsAreFree() {
        finishFrom("pick");

        JsonNode view = view();
        assertThat(view.get("status").asString()).isEqualTo("done");
        assertThat(view.get("currentStep").get("id").asString()).isEqualTo("pick");
        assertHint(hint("pick"), 1, "Ben", "SECRET hint pick 1", 0);
        assertThat(finishFrom("pick").json().get("xpEarned").asInt()).isZero();
        assertThat(jdbc.sql("SELECT xp_earned FROM scenario_progress WHERE user_id = ?").param(userId)
                .query(Integer.class).single()).isEqualTo(100);
    }

    @Test
    void submittingTheLastAnswerTwiceAtOnceAwardsXpOnce() throws Exception {
        answer("pick", "choiceId", "b");
        passLesson("first-lesson");
        answer("spot", "line", 2);

        List<Response> responses = atTheSameTime(8, () -> answer("sort", "order", SORTED));

        assertThat(responses).extracting(Response::status).containsOnlyOnce(200).containsOnly(200, 409);
        assertThat(jdbc.sql("SELECT sum(xp_earned) FROM scenario_progress WHERE user_id = ?").param(userId)
                .query(Integer.class).single()).isEqualTo(100);
        assertThat(jdbc.sql("SELECT count(*) FROM attempts WHERE user_id = ? AND step_id = 'sort'").param(userId)
                .query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void startingAScenarioTwiceAtOnceIsSafe() throws Exception {
        List<Response> responses = atTheSameTime(8, () -> answer("pick", "choiceId", "b"));

        assertThat(responses).extracting(Response::status).containsOnlyOnce(200).containsOnly(200, 409);
    }

    @Test
    void askingForHintsAtTheSameTimeNeverChargesTwiceForOneHint() throws Exception {
        List<Response> responses = atTheSameTime(8, () -> hint("pick"));

        assertThat(responses).extracting(Response::status).containsOnly(200, 409);
        assertThat(jdbc.sql("SELECT cost FROM hint_usage WHERE user_id = ? ORDER BY id").param(userId)
                .query(Integer.class).list()).containsExactly(10, 15, 25);
    }

    @Test
    void lockedScenariosCannotBeSeenOrPlayed() {
        assertError(learner.get("/api/scenarios/second"), 403, "SCENARIO_LOCKED");
        assertError(learner.post("/api/scenarios/second/answers", Map.of("stepId", "one", "choiceId", "a")),
                403, "SCENARIO_LOCKED");
        assertError(learner.post("/api/scenarios/second/hints", Map.of("stepId", "one")), 403, "SCENARIO_LOCKED");
    }

    @Test
    void requestsThatMakeNoSenseAreRefusedWithoutCountingAsAttempts() {
        assertError(learner.get("/api/scenarios/nope"), 404, "SCENARIO_NOT_FOUND");
        assertError(answer("nope", "choiceId", "a"), 404, "STEP_NOT_FOUND");
        assertError(answer("sort", "order", SORTED), 409, "STEP_MISMATCH");
        assertError(answer("pick", "choiceId", "zzz"), 400, "INVALID_ANSWER");
        assertError(answer("pick", "line", 1), 400, "INVALID_ANSWER");
        assertError(learner.post("/api/scenarios/first/answers", Map.of("choiceId", "a")), 400, "INVALID_REQUEST");
        assertError(learner.post("/api/scenarios/first/answers", "{\"stepId\":"), 400, "INVALID_REQUEST");
        assertError(answer("pick", "line", "one"), 400, "INVALID_REQUEST");

        assertThat(jdbc.sql("SELECT count(*) FROM attempts WHERE user_id = ?").param(userId)
                .query(Integer.class).single()).isZero();
        assertThat(jdbc.sql("SELECT count(*) FROM scenario_progress WHERE user_id = ?").param(userId)
                .query(Integer.class).single()).isZero();
    }

    @Test
    void usersDoNotAffectEachOther() {
        ApiClient other = newLearner();
        hint("pick");
        answer("pick", "choiceId", "a");
        answer("pick", "choiceId", "a");
        finishFrom("pick");

        JsonNode theirs = other.get("/api/scenarios/first").json();

        assertThat(statuses(other)).containsExactly("open", "locked");
        assertThat(theirs.get("status").asString()).isEqualTo("open");
        assertThat(theirs.get("revealedHints").isEmpty()).isTrue();
        assertThat(theirs.get("currentStep").get("suggestHint").asBoolean()).isFalse();
        // Naming another user in the request changes nothing: the id comes from the session.
        other.post("/api/scenarios/first/answers", Map.of("stepId", "pick", "choiceId", "a", "userId", userId));
        assertThat(jdbc.sql("SELECT count(*) FROM attempts WHERE user_id = ? AND NOT correct").param(userId)
                .query(Integer.class).single()).isEqualTo(2);
    }

    @Test
    void itemsToOrderKeepTheirPlaceOnReload() {
        answer("pick", "choiceId", "b");
        passLesson("first-lesson");
        answer("spot", "line", 2);

        JsonNode items = view().get("currentStep").get("items");

        assertThat(items.findValuesAsString("id")).containsExactlyInAnyOrderElementsOf(SORTED);
        assertThat(view().get("currentStep").get("items")).isEqualTo(items);
    }

    private Response finishFrom(String stepId) {
        if (stepId.equals("pick")) {
            answer("pick", "choiceId", "b");
            passLesson("first-lesson");
        }
        answer("spot", "line", 2);
        return answer("sort", "order", SORTED);
    }

    private void passLesson(String lessonId) {
        jdbc.sql("INSERT INTO quiz_passes (user_id, lesson_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .param(userId).param(lessonId).update();
    }

    private JsonNode view() {
        return learner.get("/api/scenarios/first").json();
    }

    private Response answer(String stepId, String field, Object value) {
        return learner.post("/api/scenarios/first/answers", Map.of("stepId", stepId, field, value));
    }

    private Response hint(String stepId) {
        return learner.post("/api/scenarios/first/hints", Map.of("stepId", stepId));
    }

    private void assertStepNumber(int number) {
        assertThat(view().get("stepNumber").asInt()).isEqualTo(number);
        assertThat(view().get("stepCount").asInt()).isEqualTo(3);
    }

    private static List<String> statuses(ApiClient client) {
        return client.get("/api/tracks/backend").json().get("scenarios").findValuesAsString("status");
    }

    private static void assertResult(
            Response response, boolean correct, String feedback, Integer xpEarned, String nextStepId) {
        assertThat(response.status()).isEqualTo(200);
        JsonNode result = response.json();
        assertThat(result.get("correct").asBoolean()).isEqualTo(correct);
        assertThat(result.get("feedback").asString()).isEqualTo(feedback);
        assertThat(result.get("xpEarned").isNull() ? null : result.get("xpEarned").asInt()).isEqualTo(xpEarned);
        assertThat(result.get("nextStepId").isNull() ? null : result.get("nextStepId").asString())
                .isEqualTo(nextStepId);
    }

    private static void assertHint(Response response, int level, String from, String text, int cost) {
        assertThat(response.status()).isEqualTo(200);
        JsonNode hint = response.json();
        assertThat(hint.get("level").asInt()).isEqualTo(level);
        assertThat(hint.get("from").asString()).isEqualTo(from);
        assertThat(hint.get("text").asString()).isEqualTo(text);
        assertThat(hint.get("cost").asInt()).isEqualTo(cost);
    }

    private static void assertError(Response response, int status, String code) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.code()).isEqualTo(code);
    }

    private static List<Response> atTheSameTime(int times, java.util.function.Supplier<Response> request)
            throws Exception {
        CyclicBarrier start = new CyclicBarrier(times);
        try (ExecutorService pool = Executors.newFixedThreadPool(times)) {
            List<Future<Response>> running = java.util.stream.IntStream.range(0, times)
                    .mapToObj(i -> pool.submit(() -> {
                        start.await();
                        return request.get();
                    }))
                    .toList();
            List<Response> responses = new java.util.ArrayList<>();
            for (Future<Response> future : running) {
                responses.add(future.get());
            }
            return responses;
        }
    }
}
