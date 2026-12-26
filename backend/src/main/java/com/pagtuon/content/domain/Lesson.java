package com.pagtuon.content.domain;

import java.util.List;

/** {@code body} is the name of the Markdown file in the same folder. */
public record Lesson(
        String id, String module, String title, Integer order, String body, List<QuizQuestion> quickCheck) {

    public Lesson {
        quickCheck = Lists.copy(quickCheck);
    }
}
