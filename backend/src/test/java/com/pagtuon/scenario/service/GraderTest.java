package com.pagtuon.scenario.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pagtuon.common.exception.ApiException;
import com.pagtuon.content.domain.ChoiceStep;
import com.pagtuon.content.domain.ChoiceStep.Choice;
import com.pagtuon.content.domain.OrderStepsStep;
import com.pagtuon.content.domain.OrderStepsStep.Item;
import com.pagtuon.content.domain.SpotBugStep;
import com.pagtuon.content.domain.Step;
import com.pagtuon.content.domain.StepFeedback;
import com.pagtuon.scenario.dto.AnswerRequest;
import com.pagtuon.scenario.service.Grader.Grade;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GraderTest {

    private static final StepFeedback FEEDBACK = new StepFeedback("yes", "no");
    private static final Step CHOICE = new ChoiceStep("?",
            List.of(new Choice("a", "A", false, "not a"), new Choice("b", "B", true, "b it is")), null, null);
    private static final Step SPOT = new SpotBugStep("?", List.of("1", "2", "3"), 2, FEEDBACK, null, null);
    private static final Step ORDER = new OrderStepsStep("?",
            List.of(new Item("x", "X"), new Item("y", "Y"), new Item("z", "Z")),
            List.of("z", "x", "y"), FEEDBACK, null, null);

    @Test
    void choiceUsesTheFeedbackOfTheChosenOption() {
        assertThat(Grader.grade(CHOICE, choice("a"))).isEqualTo(new Grade(false, "not a"));
        assertThat(Grader.grade(CHOICE, choice("b"))).isEqualTo(new Grade(true, "b it is"));
    }

    @Test
    void spotBugComparesLinesStartingAtOne() {
        assertThat(Grader.grade(SPOT, line(1))).isEqualTo(new Grade(false, "no"));
        assertThat(Grader.grade(SPOT, line(2))).isEqualTo(new Grade(true, "yes"));
    }

    @Test
    void orderMustMatchExactly() {
        assertThat(Grader.grade(ORDER, order("x", "y", "z"))).isEqualTo(new Grade(false, "no"));
        assertThat(Grader.grade(ORDER, order("z", "x", "y"))).isEqualTo(new Grade(true, "yes"));
    }

    static Stream<Arguments> answersThatDoNotFit() {
        return Stream.of(
                Arguments.of(CHOICE, choice("c")),
                Arguments.of(CHOICE, line(1)),
                Arguments.of(CHOICE, new AnswerRequest("s", null, null, null)),
                Arguments.of(CHOICE, new AnswerRequest("s", "b", 1, null)),
                Arguments.of(SPOT, line(0)),
                Arguments.of(SPOT, line(4)),
                Arguments.of(SPOT, choice("a")),
                Arguments.of(ORDER, order("z", "x")),
                Arguments.of(ORDER, order("z", "x", "x")),
                Arguments.of(ORDER, order("z", "x", "y", "y")),
                Arguments.of(ORDER, order("z", "x", null)),
                Arguments.of(ORDER, choice("z")));
    }

    @ParameterizedTest
    @MethodSource
    void answersThatDoNotFit(Step step, AnswerRequest answer) {
        assertThatThrownBy(() -> Grader.grade(step, answer))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status().value()).isEqualTo(400);
                    assertThat(e.code()).isEqualTo("INVALID_ANSWER");
                });
    }

    private static AnswerRequest choice(String id) {
        return new AnswerRequest("s", id, null, null);
    }

    private static AnswerRequest line(int line) {
        return new AnswerRequest("s", null, line, null);
    }

    private static AnswerRequest order(String... ids) {
        return new AnswerRequest("s", null, null, Arrays.asList(ids));
    }
}
