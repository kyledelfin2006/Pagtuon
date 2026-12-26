package com.pagtuon.progress.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

/** The index of the chosen answer, starting at 0, for each question id. */
public record QuizRequest(@NotNull @Size(max = 100) Map<String, Integer> answers) {
}
