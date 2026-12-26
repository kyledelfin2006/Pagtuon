package com.pagtuon.progress.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

/**
 * Says which answers were wrong, never which ones are right. {@code explanations}, by question id, would give the
 * answers away, so they are left out until every answer is right.
 */
public record QuizResult(
        boolean passed, List<String> wrongQuestionIds,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, String> explanations) {
}
