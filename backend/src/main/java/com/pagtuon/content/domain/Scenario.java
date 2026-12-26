package com.pagtuon.content.domain;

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

    /** Where a step comes in the scenario, counting from 1. */
    public int numberOf(String stepId) {
        int number = 1;
        for (String id = start; !id.equals(stepId); id = steps.get(id).next()) {
            number++;
        }
        return number;
    }
}
