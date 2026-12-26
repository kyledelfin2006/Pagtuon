package com.pagtuon.scenario.service;

import com.pagtuon.common.exception.ApiException;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.domain.Step;
import com.pagtuon.content.service.ContentCatalog;
import com.pagtuon.progress.domain.ScenarioProgress;
import com.pagtuon.progress.domain.ScenarioStatus;
import com.pagtuon.progress.domain.XpRules;
import com.pagtuon.progress.service.ProgressService;
import com.pagtuon.scenario.domain.Attempt;
import com.pagtuon.scenario.domain.HintUsage;
import com.pagtuon.scenario.dto.AnswerRequest;
import com.pagtuon.scenario.dto.AnswerResult;
import com.pagtuon.scenario.dto.HintView;
import com.pagtuon.scenario.dto.ScenarioView;
import com.pagtuon.scenario.dto.StepView;
import com.pagtuon.scenario.mapper.ScenarioViewMapper;
import com.pagtuon.scenario.repository.AttemptRepository;
import com.pagtuon.scenario.repository.HintUsageRepository;
import com.pagtuon.scenario.service.Grader.Grade;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Playing a scenario: looking at it, answering a step and asking for a hint. */
@Service
public class ScenarioService {

    private static final int WRONG_ANSWERS_BEFORE_SUGGESTING_A_HINT = 2;

    private final ContentCatalog catalog;
    private final ProgressService progress;
    private final AttemptRepository attempts;
    private final HintUsageRepository hints;
    private final JsonMapper json;

    ScenarioService(
            ContentCatalog catalog,
            ProgressService progress,
            AttemptRepository attempts,
            HintUsageRepository hints,
            JsonMapper json) {
        this.catalog = catalog;
        this.progress = progress;
        this.attempts = attempts;
        this.hints = hints;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public ScenarioView view(long userId, String scenarioId) {
        Scenario scenario = catalog.scenario(scenarioId);
        ScenarioStatus status = progress.requireUnlocked(userId, scenario);
        String stepId = progress.find(userId, scenario).map(found -> currentStep(found, scenario))
                .orElse(scenario.start());
        boolean lessonFirst = progress.needsLesson(userId, scenario, stepId);
        List<HintUsage> used = hints.findByUserIdAndScenarioIdOrderById(userId, scenario.id());

        StepView step = lessonFirst ? null : ScenarioViewMapper.step(
                userId, scenario, stepId, countForStep(used, stepId), status == ScenarioStatus.DONE,
                attempts.countWrongSinceLastCorrect(userId, scenario.id(), stepId)
                        >= WRONG_ANSWERS_BEFORE_SUGGESTING_A_HINT);
        return new ScenarioView(
                scenario.id(), scenario.title(), scenario.skill(), scenario.xp(), status,
                scenario.messages(), scenario.evidence(),
                scenario.numberOf(stepId), scenario.steps().size(), step,
                lessonFirst ? scenario.lessonId() : null,
                used.stream()
                        .filter(usage -> ScenarioViewMapper.stillExists(scenario, usage))
                        .map(usage -> ScenarioViewMapper.hint(scenario, usage))
                        .toList());
    }

    @Transactional
    public AnswerResult answer(long userId, String scenarioId, AnswerRequest request) {
        Scenario scenario = catalog.scenario(scenarioId);
        String stepId = request.stepId();
        ScenarioProgress locked = lockCurrentStep(userId, scenario, stepId);
        Step step = scenario.steps().get(stepId);

        Grade grade = Grader.grade(step, request);
        attempts.save(new Attempt(
                userId, scenario.id(), stepId, json.writeValueAsString(request), grade.correct()));

        if (!grade.correct()) {
            return new AnswerResult(false, grade.feedback(), null, stepId);
        }
        if (step.next() != null) {
            locked.moveTo(step.next());
            return new AnswerResult(true, grade.feedback(), null, step.next());
        }
        int totalHintCost = hints.findByUserIdAndScenarioIdOrderById(userId, scenario.id()).stream()
                .mapToInt(HintUsage::cost).sum();
        return new AnswerResult(
                true, grade.feedback(), progress.finish(userId, locked, scenario, totalHintCost), null);
    }

    @Transactional
    public HintView revealHint(long userId, String scenarioId, String stepId) {
        Scenario scenario = catalog.scenario(scenarioId);
        ScenarioProgress locked = lockCurrentStep(userId, scenario, stepId);

        int level = 1 + countForStep(hints.findByUserIdAndScenarioIdOrderById(userId, scenario.id()), stepId);
        if (level > scenario.steps().get(stepId).hints().size()) {
            throw ApiException.conflict("NO_MORE_HINTS", "There are no more hints for this step.");
        }
        // A replay earns no XP, so its hints cost nothing.
        int cost = locked.isCompleted() ? 0 : XpRules.hintCost(level);
        HintUsage usage = hints.save(new HintUsage(userId, scenario.id(), stepId, level, cost));
        return ScenarioViewMapper.hint(scenario, usage);
    }

    /**
     * Everything that must hold before a step can be changed. The progress row stays locked until the
     * transaction ends, so a second request for the same scenario waits and then sees the new current step.
     * The row must not be read before it is locked, or Hibernate would keep using the older copy.
     */
    private ScenarioProgress lockCurrentStep(long userId, Scenario scenario, String stepId) {
        progress.requireUnlocked(userId, scenario);
        if (!scenario.steps().containsKey(stepId)) {
            throw ApiException.notFound("STEP_NOT_FOUND", "This step does not exist.");
        }
        ScenarioProgress locked = progress.lockOrStart(userId, scenario);
        if (!stepId.equals(currentStep(locked, scenario))) {
            throw ApiException.conflict("STEP_MISMATCH", "That is not your current step.");
        }
        if (progress.needsLesson(userId, scenario, stepId)) {
            throw ApiException.conflict("LESSON_REQUIRED", "Pass the lesson's quick check first.");
        }
        return locked;
    }

    /** Falls back to the start when the saved step was removed from the content file. */
    private static String currentStep(ScenarioProgress saved, Scenario scenario) {
        return scenario.steps().containsKey(saved.currentStep()) ? saved.currentStep() : scenario.start();
    }

    private static int countForStep(List<HintUsage> used, String stepId) {
        return (int) used.stream().filter(usage -> usage.stepId().equals(stepId)).count();
    }
}
