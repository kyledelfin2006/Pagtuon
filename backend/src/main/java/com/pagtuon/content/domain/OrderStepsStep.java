package com.pagtuon.content.domain;

import java.util.List;

public record OrderStepsStep(
        String question,
        List<Item> items,
        List<String> correctOrder,
        StepFeedback feedback,
        List<Hint> hints,
        String next)
        implements Step {

    public OrderStepsStep {
        items = Lists.copy(items);
        correctOrder = Lists.copy(correctOrder);
        hints = Lists.copy(hints);
    }

    public record Item(String id, String text) {
    }
}
