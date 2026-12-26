package com.pagtuon.scenario.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * What the browser may know about a step before it is answered. There is deliberately no field for the right
 * answer, for feedback or for the text of a hint.
 *
 * <p>Only one of {@code choices}, {@code lines} and {@code items} is present, depending on {@code type}.
 */
public record StepView(
        String id,
        String type,
        String question,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<Option> choices,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<String> lines,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<Option> items,
        NextHint nextHint,
        boolean suggestHint) {

    public record Option(String id, String text) {
    }

    /** Whom to message for the next hint and what it costs. Null when no hints are left. */
    public record NextHint(String from, int cost) {
    }
}
