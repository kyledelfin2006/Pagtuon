package com.pagtuon.content.domain;

import java.util.List;

public record ChoiceStep(String question, List<Choice> choices, List<Hint> hints, String next) implements Step {

    public ChoiceStep {
        choices = Lists.copy(choices);
        hints = Lists.copy(hints);
    }

    public record Choice(String id, String text, Boolean correct, String feedback) {
    }
}
