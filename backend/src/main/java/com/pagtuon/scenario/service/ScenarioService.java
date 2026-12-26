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

    /**
     * Everything the scenario screen shows. Read only: opening a scenario never creates a progress row.
     *
     * @param userId     the signed-in user
     * @param scenarioId the scenario to show
     * @return the scenario with the current step, or without a step while the lesson is still to be passed
     * @throws ApiException 404 if there is no such scenario, 403 if it is locked
     */
    @Transactional(readOnly = true)
    public ScenarioView view(long userId, String scenarioId) {
        // Unknown ids and locked scenarios are refused before anything else is read.
        Scenario scenario = catalog.scenario(scenarioId);
        ScenarioStatus status = progress.requireUnlocked(userId, scenario);
        // A user who has not answered or asked for a hint yet has no row, and sees the first step.
        String stepId = progress.find(userId, scenario).map(found -> currentStep(found, scenario))
                .orElse(scenario.start());
        // The step after the lesson stays hidden until its quick check is passed.
        boolean lessonFirst = progress.needsLesson(userId, scenario, stepId);
        // Every hint revealed in this scenario, so that the chats keep their history.
        List<HintUsage> used = hints.findByUserIdAndScenarioIdOrderById(userId, scenario.id());

        // The mapper builds the step without its answers. A hint is suggested after enough wrong answers, and a
        // finished scenario is a replay, in which hints are free.
        StepView step = lessonFirst ? null : ScenarioViewMapper.step(
                userId, scenario, stepId, countForStep(used, stepId), status == ScenarioStatus.DONE,
                attempts.countWrongSinceLastCorrect(userId, scenario.id(), stepId)
                        >= WRONG_ANSWERS_BEFORE_SUGGESTING_A_HINT);
        // The messages and evidence hold nothing secret, so the content records are sent as they are.
        return new ScenarioView(
                scenario.id(), scenario.title(), scenario.skill(), scenario.xp(), status,
                scenario.messages(), scenario.evidence(),
                scenario.numberOf(stepId), scenario.steps().size(), step,
                lessonFirst ? scenario.lessonId() : null,
                used.stream()
                        // Skips hints that were removed from the content after the user asked for them.
                        .filter(usage -> ScenarioViewMapper.stillExists(scenario, usage))
                        .map(usage -> ScenarioViewMapper.hint(scenario, usage))
                        .toList());
    }

    /**
     * Grades one answer and moves the user on when it is right. One transaction, so the attempt, the new position
     * and any XP are saved together or not at all.
     *
     * @param userId     the signed-in user
     * @param scenarioId the scenario being played
     * @param request    the step being answered and the answer
     * @return whether it was right, the feedback, the XP if this finished the scenario, and the step to show next
     * @throws ApiException if the step cannot be answered now, or the answer does not fit its type
     */
    @Transactional
    public AnswerResult answer(long userId, String scenarioId, AnswerRequest request) {
        Scenario scenario = catalog.scenario(scenarioId);
        String stepId = request.stepId();
        // Lock the user's row first. A second submit waits here until this one has committed.
        ScenarioProgress locked = lockCurrentStep(userId, scenario, stepId);
        Step step = scenario.steps().get(stepId);

        // A malformed answer is refused here, before an attempt is recorded.
        Grade grade = Grader.grade(step, request);
        // Right or wrong, the attempt is kept. It drives the hint suggestion.
        attempts.save(new Attempt(
                userId, scenario.id(), stepId, json.writeValueAsString(request), grade.correct()));

        // Wrong: the user stays on this step.
        if (!grade.correct()) {
            return new AnswerResult(false, grade.feedback(), null, stepId);
        }
        // Right, with more steps to go: move to the next one.
        if (step.next() != null) {
            locked.moveTo(step.next());
            return new AnswerResult(true, grade.feedback(), null, step.next());
        }
        // Right on the last step: the XP is 100 less what the hints cost, but at least 50.
        int totalHintCost = hints.findByUserIdAndScenarioIdOrderById(userId, scenario.id()).stream()
                .mapToInt(HintUsage::cost).sum();
        return new AnswerResult(
                true, grade.feedback(), progress.finish(userId, locked, scenario, totalHintCost), null);
    }

    /**
     * Reveals the next hint of the current step and records its cost.
     *
     * @param userId     the signed-in user
     * @param scenarioId the scenario being played
     * @param stepId     must be the user's current step
     * @return the hint
     * @throws ApiException 409 when the step has no hints left, or the step cannot be played now
     */
    @Transactional
    public HintView revealHint(long userId, String scenarioId, String stepId) {
        Scenario scenario = catalog.scenario(scenarioId);
        // The same guards and lock as answering, so two requests cannot reveal the same hint.
        ScenarioProgress locked = lockCurrentStep(userId, scenario, stepId);

        // Hints come in order, so the next level is one more than the number already revealed.
        int level = 1 + countForStep(hints.findByUserIdAndScenarioIdOrderById(userId, scenario.id()), stepId);
        if (level > scenario.steps().get(stepId).hints().size()) {
            throw ApiException.conflict("NO_MORE_HINTS", "There are no more hints for this step.");
        }
        // A replay earns no XP, so its hints cost nothing.
        int cost = locked.isCompleted() ? 0 : XpRules.hintCost(level);
        // The cost is stored with the hint and subtracted when the scenario is finished.
        HintUsage usage = hints.save(new HintUsage(userId, scenario.id(), stepId, level, cost));
        return ScenarioViewMapper.hint(scenario, usage);
    }

    /**
     * Everything that must hold before a step can be changed. The progress row stays locked until the
     * transaction ends, so a second request for the same scenario waits and then sees the new current step.
     * The row must not be read before it is locked, or Hibernate would keep using the older copy.
     */
    private ScenarioProgress lockCurrentStep(long userId, Scenario scenario, String stepId) {
        // 1. The scenario must be open to this user.
        progress.requireUnlocked(userId, scenario);
        // 2. The step must exist in this scenario.
        if (!scenario.steps().containsKey(stepId)) {
            throw ApiException.notFound("STEP_NOT_FOUND", "This step does not exist.");
        }
        // 3. Create the row on the first visit and lock it.
        ScenarioProgress locked = progress.lockOrStart(userId, scenario);
        // 4. Only the current step can be played. This also stops a repeated submit.
        if (!stepId.equals(currentStep(locked, scenario))) {
            throw ApiException.conflict("STEP_MISMATCH", "That is not your current step.");
        }
        // 5. The lesson's quick check must be passed first.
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
