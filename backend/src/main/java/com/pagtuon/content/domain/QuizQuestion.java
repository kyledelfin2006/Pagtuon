package com.pagtuon.content.domain;

import java.util.List;

/**
 * {@code answer} is the zero-based index of the right choice. It must never reach the browser. {@code explanation}
 * gives it away too, so it is sent only after the quick check is passed.
 */
public record QuizQuestion(String id, String question, List<String> choices, Integer answer, String explanation) {

    public QuizQuestion {
        choices = Lists.copy(choices);
    }
}
