package com.pagtuon.content.domain;

import java.util.List;
import java.util.Map;

/**
 * A story played one step at a time, as written in its content file.
 *
 * @param skill           earned by completing the scenario
 * @param lessonId        the lesson that interrupts it
 * @param lessonAfterStep the step after which that lesson is due
 * @param xp              what completing it is worth before hint costs
 * @param messages        the opening chat
 * @param evidence        logs, tickets and code to look at
 * @param start           the id of the first step
 * @param steps           all steps by id, linked by their {@code next}
 */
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
