package com.pagtuon.content.service;

import com.pagtuon.common.exception.ApiException;
import com.pagtuon.content.domain.Lesson;
import com.pagtuon.content.domain.Scenario;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All lessons and scenarios, read once at startup and never changed. */
public class ContentCatalog {

    private final Map<String, Lesson> lessons = new LinkedHashMap<>();
    private final Map<String, String> markdownByLesson;
    private final Map<String, Scenario> scenarios = new LinkedHashMap<>();

    ContentCatalog(List<Lesson> lessons, Map<String, String> markdownByLesson, List<Scenario> scenariosInOrder) {
        lessons.stream()
                .sorted(Comparator.comparing(Lesson::module).thenComparing(Lesson::order))
                .forEach(lesson -> this.lessons.put(lesson.id(), lesson));
        this.markdownByLesson = Map.copyOf(markdownByLesson);
        scenariosInOrder.forEach(scenario -> scenarios.put(scenario.id(), scenario));
    }

    /** Sorted by module, then by position within the module. */
    public List<Lesson> lessons() {
        return List.copyOf(lessons.values());
    }

    /** @throws ApiException 404 if there is no lesson with this id */
    public Lesson lesson(String id) {
        return found(lessons.get(id), "LESSON_NOT_FOUND", "This lesson does not exist.");
    }

    /** The text of a lesson. */
    public String markdown(Lesson lesson) {
        return markdownByLesson.get(lesson.id());
    }

    /** In the order they unlock. */
    public List<Scenario> scenarios() {
        return List.copyOf(scenarios.values());
    }

    /** @throws ApiException 404 if there is no scenario with this id */
    public Scenario scenario(String id) {
        return found(scenarios.get(id), "SCENARIO_NOT_FOUND", "This scenario does not exist.");
    }

    /** The scenario that must be completed before this one opens. Empty for the first. */
    public Optional<Scenario> previousOf(Scenario scenario) {
        List<Scenario> all = new ArrayList<>(scenarios.values());
        int index = all.indexOf(scenario);
        return index <= 0 ? Optional.empty() : Optional.of(all.get(index - 1));
    }

    private static <T> T found(T value, String code, String message) {
        if (value == null) {
            throw ApiException.notFound(code, message);
        }
        return value;
    }
}
