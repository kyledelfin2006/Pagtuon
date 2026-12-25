package com.pagtuon.scenario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HintRequest(@NotBlank @Size(max = 100) String stepId) {
}
