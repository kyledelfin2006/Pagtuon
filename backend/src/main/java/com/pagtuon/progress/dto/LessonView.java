package com.pagtuon.progress.dto;

import java.util.List;

/** The quick check is sent without its answers. */
public record LessonView(
        String id, String module, String title, String markdown, List<Question> quickCheck, boolean passed) {

    public record Question(String id, String question, List<String> choices) {
    }
}
