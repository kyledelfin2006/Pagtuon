package com.pagtuon.progress;

import java.util.List;

/** Says which answers were wrong, never which ones are right. */
public record QuizResult(boolean passed, List<String> wrongQuestionIds) {
}
