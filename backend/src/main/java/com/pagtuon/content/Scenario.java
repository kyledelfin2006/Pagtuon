package com.pagtuon.content;

import java.util.List;
import java.util.Map;

public record Scenario(
        String id,
        String track,
        String title,
        String skill,
        Difficulty difficulty,
        String lessonId,
        String lessonAfterStep,
        Integer xp,
        List<Message> messages,
        List<Evidence> evidence,
        String start,
        Map<String, Step> steps) {

    public Scenario {
        messages = Lists.copy(messages);
        evidence = Lists.copy(evidence);
        steps = steps == null ? Map.of() : Map.copyOf(steps);
    }

    /** The step that may only be answered once the lesson's quick check is passed. */
    public String firstStepAfterLesson() {
        return steps.get(lessonAfterStep).next();
    }
}
