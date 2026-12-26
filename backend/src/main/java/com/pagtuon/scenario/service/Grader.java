package com.pagtuon.scenario.service;

import com.pagtuon.common.exception.ApiException;
import com.pagtuon.content.domain.ChoiceStep;
import com.pagtuon.content.domain.OrderStepsStep;
import com.pagtuon.content.domain.SpotBugStep;
import com.pagtuon.content.domain.Step;
import com.pagtuon.content.domain.StepFeedback;
import com.pagtuon.scenario.dto.AnswerRequest;
import java.util.HashSet;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Decides whether an answer is right. Pure logic: it knows nothing about users, XP or the database. */
final class Grader {

    record Grade(boolean correct, String feedback) {
    }

    private Grader() {
    }

    /** An answer that does not fit the step is refused with a 400 and does not count as an attempt. */
    static Grade grade(Step step, AnswerRequest answer) {
        long given = Stream.of(answer.choiceId(), answer.line(), answer.order()).filter(Objects::nonNull).count();
        if (given != 1) {
            throw invalid();
        }
        return switch (step) {
            case ChoiceStep choice -> gradeChoice(choice, answer);
            case SpotBugStep spotBug -> gradeLine(spotBug, answer);
            case OrderStepsStep order -> gradeOrder(order, answer);
        };
    }

    private static Grade gradeChoice(ChoiceStep step, AnswerRequest answer) {
        return step.choices().stream()
                .filter(choice -> choice.id().equals(answer.choiceId()))
                .findFirst()
                .map(choice -> new Grade(choice.correct(), choice.feedback()))
                .orElseThrow(Grader::invalid);
    }

    private static Grade gradeLine(SpotBugStep step, AnswerRequest answer) {
        if (answer.line() == null || answer.line() < 1 || answer.line() > step.lines().size()) {
            throw invalid();
        }
        return grade(answer.line().equals(step.correctLine()), step.feedback());
    }

    private static Grade gradeOrder(OrderStepsStep step, AnswerRequest answer) {
        var expected = step.items().stream().map(OrderStepsStep.Item::id).collect(Collectors.toSet());
        if (answer.order() == null
                || answer.order().size() != expected.size()
                || !expected.equals(new HashSet<>(answer.order()))) {
            throw invalid();
        }
        return grade(answer.order().equals(step.correctOrder()), step.feedback());
    }

    private static Grade grade(boolean correct, StepFeedback feedback) {
        return new Grade(correct, correct ? feedback.correct() : feedback.incorrect());
    }

    private static ApiException invalid() {
        return ApiException.badRequest("INVALID_ANSWER", "This answer does not fit the question.");
    }
}
