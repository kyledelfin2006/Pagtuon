package com.pagtuon.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.pagtuon.content.config.ContentConfig;
import com.pagtuon.content.config.ContentProperties;
import com.pagtuon.content.domain.Channel;
import com.pagtuon.content.domain.ChoiceStep;
import com.pagtuon.content.domain.Message;
import com.pagtuon.content.domain.OrderStepsStep;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.domain.SpotBugStep;
import com.pagtuon.content.exception.InvalidContentException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.util.FileSystemUtils;

/** Copies the valid test content, breaks one thing, and expects a message that names the file and the problem. */
class ContentLoaderTest {

    private static final String LESSON = "lessons/first-lesson.json";
    private static final String SCENARIO = "scenarios/001-first.json";

    @TempDir
    Path root;

    @BeforeEach
    void copyValidContent() throws IOException {
        FileSystemUtils.copyRecursively(Path.of("src/test/resources/content"), root);
    }

    @Test
    void readsEveryStepTypeAndKeepsScenariosInFileOrder() {
        ContentCatalog catalog = new ContentLoader().load(root);

        assertThat(catalog.scenarios()).extracting(Scenario::id).containsExactly("first", "second");
        Scenario first = catalog.scenario("first");
        assertThat(first.steps().get("pick")).isInstanceOf(ChoiceStep.class);
        assertThat(first.steps().get("spot")).isInstanceOf(SpotBugStep.class);
        assertThat(first.steps().get("sort")).isInstanceOf(OrderStepsStep.class);
        assertThat(first.messages()).extracting(Message::channel).containsExactly(Channel.GROUP, Channel.DIRECT);
        assertThat(catalog.previousOf(first)).isEmpty();
        assertThat(catalog.previousOf(catalog.scenario("second"))).contains(first);
    }

    static Stream<Arguments> brokenContent() {
        return Stream.of(
                arguments(LESSON, "\"id\": \"first-lesson\"", "\"id\": \"other\"", "does not match the file name"),
                arguments(LESSON, "\"title\": \"First lesson\"", "\"title\": \" \"", "title is missing"),
                arguments(LESSON, "first-lesson.md", "missing.md", "the file missing.md is missing"),
                arguments(LESSON, "first-lesson.md", "../../../secret.md", "body must be the name of a .md file"),
                arguments(LESSON, "\"answer\": 1", "\"answer\": 2", "answer must be the index"),
                arguments(LESSON, "SECRET explanation q1", " ", "explanation is missing"),
                arguments(LESSON, "\"id\": \"q2\"", "\"id\": \"q1\"", "the id is used twice"),
                arguments("lessons/second-lesson.json", "module-two", "module-one", "has order 1"),
                arguments(SCENARIO, "\"id\": \"first\"", "\"id\": \"second\"", "'second' is already used"),
                arguments(SCENARIO, "\"track\": \"backend\"", "\"track\": \"frontend\"", "track must be 'backend'"),
                arguments(SCENARIO, "\"difficulty\": \"beginner\",", "", "difficulty is missing"),
                arguments(SCENARIO, "\"xp\": 100", "\"xp\": 90", "xp must be 100"),
                arguments(SCENARIO, "\"lessonId\": \"first-lesson\"", "\"lessonId\": \"x\"", "does not match a lesson"),
                arguments(SCENARIO, "\"lessonAfterStep\": \"pick\"", "\"lessonAfterStep\": \"x\"", "'x' is not a step"),
                arguments(SCENARIO, "\"lessonAfterStep\": \"pick\"", "\"lessonAfterStep\": \"sort\"",
                        "must not be the last step"),
                arguments(SCENARIO, "\"start\": \"pick\"", "\"start\": \"x\"", "start 'x' is not a step"),
                arguments(SCENARIO, "\"start\": \"pick\"", "\"start\": \"spot\"", "'pick' is never reached"),
                arguments(SCENARIO, "\"next\": \"sort\"", "\"next\": \"x\"", "next 'x' is not a step"),
                arguments(SCENARIO, "\"next\": null", "\"next\": \"pick\"", "loop back to 'pick'"),
                arguments(SCENARIO, "\"correct\": true", "\"correct\": false", "no choice is correct"),
                arguments(SCENARIO, "\"SECRET feedback pick a\"", "\"\"", "every choice's feedback is missing"),
                arguments(SCENARIO, "\"correctLine\": 2", "\"correctLine\": 4", "correctLine must be one of the lines"),
                arguments(SCENARIO, "\"correctLine\": 2", "\"correctLine\": 0", "correctLine must be one of the lines"),
                arguments(SCENARIO, "[\"w\", \"x\", \"y\", \"z\"]", "[\"w\", \"x\", \"y\", \"y\"]",
                        "must list every item exactly once"),
                arguments(SCENARIO, "\"text\": \"SECRET hint pick 1\"", "\"text\": \"\"", "every hint's text is missing"),
                arguments(SCENARIO, "\"SECRET hint pick 3\" }",
                        "\"SECRET hint pick 3\" }, { \"from\": \"Ana\", \"text\": \"4\" }", "more than 3 hints"),
                // The next ones are caught while reading the JSON.
                arguments(SCENARIO, "\"channel\": \"direct\"", "\"channel\": \"email\"", "001-first.json: "),
                arguments(SCENARIO, "\"type\": \"ticket\"", "\"type\": \"rumour\"", "001-first.json: "),
                arguments(SCENARIO, "\"type\": \"spot_bug\"", "\"type\": \"essay\"", "001-first.json: "),
                arguments(SCENARIO, "\"difficulty\": \"beginner\"", "\"difficulty\": \"hard\"", "001-first.json: "),
                arguments(SCENARIO, "\"title\":", "\"titel\":", "titel"),
                arguments(SCENARIO, "\"xp\": 100", "\"xp\": 100, \"xp\": 100", "xp"),
                arguments(SCENARIO, "\"xp\": 100", "\"xp\": \"100\"", "001-first.json: "),
                arguments(SCENARIO, "\"start\"", "start", "001-first.json: "));
    }

    @ParameterizedTest(name = "{0}: {1} -> {2}")
    @MethodSource
    void brokenContent(String file, String find, String replacement, String expected) throws IOException {
        Path path = root.resolve("backend").resolve(file);
        String original = Files.readString(path);
        assertThat(original).contains(find);
        Files.writeString(path, original.replace(find, replacement));

        InvalidContentException error =
                catchThrowableOfType(InvalidContentException.class, () -> new ContentLoader().load(root));

        assertThat(error.problems()).anySatisfy(problem -> assertThat(problem).contains(expected));
    }

    @Test
    void reportsEveryProblemAtOnce() throws IOException {
        Path path = root.resolve("backend").resolve(SCENARIO);
        Files.writeString(path, Files.readString(path)
                .replace("\"xp\": 100", "\"xp\": 1").replace("\"correctLine\": 2", "\"correctLine\": 9"));

        assertThatThrownBy(() -> new ContentLoader().load(root))
                .hasMessageContaining("001-first.json: xp must be 100")
                .hasMessageContaining("001-first.json, step spot: correctLine");
    }

    @Test
    void invalidContentStopsStartup() throws IOException {
        ApplicationContextRunner app = new ApplicationContextRunner()
                .withUserConfiguration(ContentConfig.class)
                .withBean(ContentProperties.class, () -> new ContentProperties(root.toString()));
        app.run(context -> assertThat(context).hasNotFailed());

        Files.delete(root.resolve("backend/lessons/first-lesson.md"));

        app.run(context -> assertThat(context).getFailure().rootCause()
                .isInstanceOf(InvalidContentException.class));
    }
}
