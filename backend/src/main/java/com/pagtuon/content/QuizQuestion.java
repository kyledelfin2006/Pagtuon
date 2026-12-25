package com.pagtuon.content;

import java.util.List;

/** {@code answer} is the zero-based index of the right choice. It must never reach the browser. */
public record QuizQuestion(String id, String question, List<String> choices, Integer answer) {

    public QuizQuestion {
        choices = Lists.copy(choices);
    }
}
