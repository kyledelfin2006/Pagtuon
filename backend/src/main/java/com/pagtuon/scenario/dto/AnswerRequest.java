package com.pagtuon.scenario.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Only the field that matches the step's type may be set. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnswerRequest(
        @NotBlank @Size(max = 100) String stepId,
        @Size(max = 100) String choiceId,
        Integer line,
        @Size(max = 100) List<@Size(max = 100) String> order) {
}
