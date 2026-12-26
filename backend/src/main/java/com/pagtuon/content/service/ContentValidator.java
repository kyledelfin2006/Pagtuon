package com.pagtuon.content.service;

import com.pagtuon.content.domain.ChoiceStep;
import com.pagtuon.content.domain.Evidence;
import com.pagtuon.content.domain.Hint;
import com.pagtuon.content.domain.Lesson;
import com.pagtuon.content.domain.Message;
import com.pagtuon.content.domain.OrderStepsStep;
import com.pagtuon.content.domain.QuizQuestion;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.domain.SpotBugStep;
import com.pagtuon.content.domain.Step;
import com.pagtuon.content.domain.StepFeedback;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Checks the rules that the JSON structure alone cannot express. */
class ContentValidator {

    private static final int SCENARIO_XP = 100;
    private static final int MAX_HINTS = 3;
    /** Ids and names end up in URLs, database columns and file paths. */
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");
    /** No slashes or dots before the extension, so the path cannot leave the lessons folder. */
    private static final Pattern MARKDOWN_FILE = Pattern.compile("[A-Za-z0-9_-]+\\.md");

    private final List<String> problems = new ArrayList<>();

    /** The name put in front of each problem: the file, then the step or question inside it. */
    private String place = "";

    /** Both maps are keyed by file name. Returns every problem found, or an empty list. */
    List<String> validate(Path lessonFolder, Map<String, Lesson> lessons, Map<String, Scenario> scenarios) {
        // Used to spot duplicates across files.
        Set<String> lessonIds = new HashSet<>();
        Set<String> positions = new HashSet<>();
        // Check each lesson on its own, then that its id and position are not taken.
        lessons.forEach((file, lesson) -> {
            place = file;
            validateLesson(file, lesson, lessonFolder);
            check(lessonIds.add(lesson.id()), "the id '" + lesson.id() + "' is already used");
            check(positions.add(lesson.module() + " " + lesson.order()),
                    "another lesson in this module has order " + lesson.order());
        });

        // Then the scenarios. At least one is needed.
        place = "scenarios";
        check(!scenarios.isEmpty(), "there are no scenario files");
        Set<String> scenarioIds = new HashSet<>();
        // Each scenario may only point at a lesson that exists.
        scenarios.forEach((file, scenario) -> {
            place = file;
            validateScenario(file, scenario, lessonIds);
            place = file;
            // Checking the steps changed the label, so it was set back above.
            check(scenarioIds.add(scenario.id()), "the id '" + scenario.id() + "' is already used");
        });
        return problems;
    }

    /** The lesson's fields, its Markdown file and its quick check. */
    private void validateLesson(String file, Lesson lesson, Path lessonFolder) {
        validId("id", lesson.id());
        check(file.equals(lesson.id() + ".json"), "the id '" + lesson.id() + "' does not match the file name");
        text("module", lesson.module());
        text("title", lesson.title());
        check(lesson.order() != null, "order is missing");
        if (lesson.body() == null || !MARKDOWN_FILE.matcher(lesson.body()).matches()) {
            problem("body must be the name of a .md file in the same folder");
        } else {
            check(Files.isRegularFile(lessonFolder.resolve(lesson.body())), "the file " + lesson.body() + " is missing");
        }

        check(!lesson.quickCheck().isEmpty(), "quickCheck has no questions");
        Set<String> questionIds = new HashSet<>();
        for (QuizQuestion question : lesson.quickCheck()) {
            place = file + ", question " + question.id();
            validId("id", question.id());
            check(questionIds.add(question.id()), "the id is used twice");
            text("question", question.question());
            text("explanation", question.explanation());
            question.choices().forEach(choice -> text("every choice", choice));
            check(question.choices().size() >= 2, "at least two choices are needed");
            check(question.answer() != null && question.answer() >= 0 && question.answer() < question.choices().size(),
                    "answer must be the index of one of the choices, starting at 0");
        }
        place = file;
    }

    /** One scenario: its fields, messages, evidence, each step and how the steps link. */
    private void validateScenario(String file, Scenario scenario, Set<String> lessonIds) {
        // The number at the start of the file name decides the unlock order.
        check(file.matches("\\d{3}-.+"), "the file name must start with three digits and a dash, such as 001-");
        validId("id", scenario.id());
        check(ContentLoader.TRACK.equals(scenario.track()), "track must be '" + ContentLoader.TRACK + "'");
        text("title", scenario.title());
        text("skill", scenario.skill());
        // The limit of the database column.
        check(scenario.skill() == null || scenario.skill().length() <= 200, "skill is longer than 200 characters");
        check(scenario.difficulty() != null, "difficulty is missing");
        check(scenario.xp() != null && scenario.xp() == SCENARIO_XP, "xp must be " + SCENARIO_XP);
        // The lesson that interrupts the scenario must exist.
        check(scenario.lessonId() != null && lessonIds.contains(scenario.lessonId()),
                "lessonId '" + scenario.lessonId() + "' does not match a lesson");

        // A scenario opens with at least one message.
        check(!scenario.messages().isEmpty(), "there are no messages");
        for (Message message : scenario.messages()) {
            text("every message's from", message.from());
            text("every message's role", message.role());
            text("every message's text", message.text());
        }
        // Evidence is optional, but each entry must be complete.
        for (Evidence evidence : scenario.evidence()) {
            check(evidence.type() != null, "every evidence needs a type");
            text("every evidence's content", evidence.content());
        }

        // Check each step, naming it in any problem found.
        scenario.steps().forEach((id, step) -> {
            place = file + ", step " + id;
            validId("the step id", id);
            validateStep(step);
        });
        place = file;
        // Last, check that the steps form one chain.
        validateOrderOfSteps(scenario);
    }

    /** Following next from the start must visit every step once and then stop. */
    private void validateOrderOfSteps(Scenario scenario) {
        Map<String, Step> steps = scenario.steps();
        // Without a valid start there is no chain to follow.
        if (scenario.start() == null || !steps.containsKey(scenario.start())) {
            problem("start '" + scenario.start() + "' is not a step");
            return;
        }
        Set<String> visited = new HashSet<>();
        String id = scenario.start();
        // Walk from step to step until a step has no next.
        while (id != null) {
            // A link to a step that is not there.
            if (!steps.containsKey(id)) {
                problem("next '" + id + "' is not a step");
                return;
            }
            // A step seen before means the scenario would never end.
            if (!visited.add(id)) {
                problem("the steps loop back to '" + id + "'");
                return;
            }
            id = steps.get(id).next();
        }
        // Any step the walk did not reach can never be played.
        steps.keySet().stream().filter(step -> !visited.contains(step)).sorted()
                .forEach(step -> problem("the step '" + step + "' is never reached"));

        // The lesson goes between two steps, so the one before it needs a successor.
        Step beforeLesson = scenario.lessonAfterStep() == null ? null : steps.get(scenario.lessonAfterStep());
        if (beforeLesson == null) {
            problem("lessonAfterStep '" + scenario.lessonAfterStep() + "' is not a step");
        } else {
            check(beforeLesson.next() != null, "lessonAfterStep must not be the last step");
        }
    }

    /** What every step needs, then the rules of its own type. */
    private void validateStep(Step step) {
        text("question", step.question());
        // Each hint level has a price, and there are only three prices.
        check(step.hints().size() <= MAX_HINTS, "there are more than " + MAX_HINTS + " hints");
        for (Hint hint : step.hints()) {
            text("every hint's from", hint.from());
            text("every hint's text", hint.text());
        }
        // Step is sealed, so no type can be forgotten.
        switch (step) {
            // Choices carry their own feedback.
            case ChoiceStep choice -> validateChoice(choice);
            // The faulty line must be one of the lines shown.
            case SpotBugStep spotBug -> {
                check(spotBug.correctLine() != null && spotBug.correctLine() >= 1
                        && spotBug.correctLine() <= spotBug.lines().size(),
                        "correctLine must be one of the lines, starting at 1");
                validateFeedback(spotBug.feedback());
            }
            // The correct order must use every item once.
            case OrderStepsStep order -> validateOrder(order);
        }
    }

    /** Unique ids, text and feedback on every choice, and at least one correct. */
    private void validateChoice(ChoiceStep step) {
        Set<String> ids = new HashSet<>();
        for (ChoiceStep.Choice choice : step.choices()) {
            validId("every choice's id", choice.id());
            check(ids.add(choice.id()), "the choice id '" + choice.id() + "' is used twice");
            text("every choice's text", choice.text());
            text("every choice's feedback", choice.feedback());
            check(choice.correct() != null, "the choice '" + choice.id() + "' does not say whether it is correct");
        }
        check(step.choices().stream().anyMatch(choice -> Boolean.TRUE.equals(choice.correct())),
                "no choice is correct");
    }

    /** At least two items with unique ids, a complete correct order and feedback. */
    private void validateOrder(OrderStepsStep step) {
        Set<String> ids = new HashSet<>();
        for (OrderStepsStep.Item item : step.items()) {
            validId("every item's id", item.id());
            check(ids.add(item.id()), "the item id '" + item.id() + "' is used twice");
            text("every item's text", item.text());
        }
        check(ids.size() >= 2, "at least two items are needed");
        check(step.correctOrder().size() == ids.size() && ids.equals(new HashSet<>(step.correctOrder())),
                "correctOrder must list every item exactly once");
        validateFeedback(step.feedback());
    }

    /** Feedback for both a right and a wrong answer. */
    private void validateFeedback(StepFeedback feedback) {
        if (feedback == null) {
            problem("feedback is missing");
        } else {
            text("feedback.correct", feedback.correct());
            text("feedback.incorrect", feedback.incorrect());
        }
    }

    /** Records a problem unless the value is a safe id. */
    private void validId(String name, String value) {
        check(value != null && ID.matcher(value).matches(),
                name + " must be 1 to 100 letters, digits, dashes or underscores");
    }

    /** Records a problem if the value is missing or blank. */
    private void text(String name, String value) {
        check(value != null && !value.isBlank(), name + " is missing");
    }

    /** Records the message as a problem when the condition is false. */
    private void check(boolean ok, String message) {
        if (!ok) {
            problem(message);
        }
    }

    /** Records a problem, labelled with where it was found. */
    private void problem(String message) {
        problems.add(place + ": " + message);
    }
}
