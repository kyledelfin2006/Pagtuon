package com.pagtuon.progress.service;

import com.pagtuon.common.exception.ApiException;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.service.ContentCatalog;
import com.pagtuon.progress.domain.ScenarioProgress;
import com.pagtuon.progress.domain.ScenarioStatus;
import com.pagtuon.progress.domain.SkillEarned;
import com.pagtuon.progress.domain.XpRules;
import com.pagtuon.progress.dto.ProgressView;
import com.pagtuon.progress.repository.QuizPassRepository;
import com.pagtuon.progress.repository.ScenarioProgressRepository;
import com.pagtuon.progress.repository.SkillEarnedRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Where each user stands: which scenarios are open, the current step, and the XP and skills earned. */
@Service
public class ProgressService {

    private final ContentCatalog catalog;
    private final ScenarioProgressRepository progress;
    private final SkillEarnedRepository skills;
    private final QuizPassRepository quizPasses;

    ProgressService(
            ContentCatalog catalog,
            ScenarioProgressRepository progress,
            SkillEarnedRepository skills,
            QuizPassRepository quizPasses) {
        this.catalog = catalog;
        this.progress = progress;
        this.skills = skills;
        this.quizPasses = quizPasses;
    }

    @Transactional(readOnly = true)
    public Set<String> completedScenarioIds(long userId) {
        return progress.findCompleted(userId).stream().map(ScenarioProgress::scenarioId).collect(Collectors.toSet());
    }

    /** Scenarios unlock in order: each one opens when the one before it is completed. */
    public ScenarioStatus status(Scenario scenario, Set<String> completedIds) {
        if (completedIds.contains(scenario.id())) {
            return ScenarioStatus.DONE;
        }
        boolean open = catalog.previousOf(scenario)
                .map(previous -> completedIds.contains(previous.id()))
                .orElse(true);
        return open ? ScenarioStatus.OPEN : ScenarioStatus.LOCKED;
    }

    @Transactional(readOnly = true)
    public ScenarioStatus requireUnlocked(long userId, Scenario scenario) {
        ScenarioStatus status = status(scenario, completedScenarioIds(userId));
        if (status == ScenarioStatus.LOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SCENARIO_LOCKED", "Finish the previous scenario first.");
        }
        return status;
    }

    @Transactional(readOnly = true)
    public Optional<ScenarioProgress> find(long userId, Scenario scenario) {
        return progress.findByUserIdAndScenarioId(userId, scenario.id());
    }

    /**
     * Returns the user's row for this scenario, creating it on the first visit, and locks it until the
     * surrounding transaction ends. This is what makes double submits safe: the second one waits here and
     * then sees what the first one changed.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public ScenarioProgress lockOrStart(long userId, Scenario scenario) {
        progress.insertIfAbsent(userId, scenario.id(), scenario.start());
        return progress.findForUpdate(userId, scenario.id());
    }

    /**
     * Finishes a run through the scenario and returns the XP it earned, which is 0 for a replay. The user is
     * then back at the first step, ready to play again.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int finish(long userId, ScenarioProgress locked, Scenario scenario, int totalHintCost) {
        locked.moveTo(scenario.start());
        if (locked.isCompleted()) {
            return 0;
        }
        int xp = XpRules.scenarioXp(totalHintCost);
        locked.complete(xp);
        skills.insertIfAbsent(userId, scenario.skill(), scenario.id());
        return xp;
    }

    /** Whether the user must pass the lesson's quick check before answering this step. */
    @Transactional(readOnly = true)
    public boolean needsLesson(long userId, Scenario scenario, String stepId) {
        return stepId.equals(scenario.firstStepAfterLesson())
                && !quizPasses.existsByUserIdAndLessonId(userId, scenario.lessonId());
    }

    @Transactional(readOnly = true)
    public ProgressView summary(long userId) {
        List<ScenarioProgress> completed = progress.findCompleted(userId);
        int totalXp = completed.stream().mapToInt(ScenarioProgress::xpEarned).sum();
        // A scenario may have been removed from the content since it was completed. Its XP still counts.
        Set<String> known = catalog.scenarios().stream().map(Scenario::id).collect(Collectors.toSet());
        return new ProgressView(
                totalXp,
                XpRules.level(totalXp),
                completed.stream()
                        .filter(done -> known.contains(done.scenarioId()))
                        .map(done -> new ProgressView.CompletedScenario(
                                done.scenarioId(),
                                catalog.scenario(done.scenarioId()).title(),
                                done.xpEarned(),
                                done.completedAt()))
                        .toList(),
                skills.findByUserIdOrderByEarnedAt(userId).stream().map(SkillEarned::skill).toList());
    }
}
