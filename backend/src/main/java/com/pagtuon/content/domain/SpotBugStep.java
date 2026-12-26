package com.pagtuon.content.domain;

import java.util.List;

/** {@code correctLine} starts at 1. */
public record SpotBugStep(
        String question, List<String> lines, Integer correctLine, StepFeedback feedback, List<Hint> hints, String next)
        implements Step {

    public SpotBugStep {
        lines = Lists.copy(lines);
        hints = Lists.copy(hints);
    }
}
