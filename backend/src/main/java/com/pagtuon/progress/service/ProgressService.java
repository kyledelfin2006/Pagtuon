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

    /** The ids of the scenarios this user has completed. */
    @Transactional(readOnly = true)
    public Set<String> completedScenarioIds(long userId) {
        return progress.findCompleted(userId).stream().map(ScenarioProgress::scenarioId).collect(Collectors.toSet());
    }

    /** Scenarios unlock in order: each one opens when the one before it is completed. */
    public ScenarioStatus status(Scenario scenario, Set<String> completedIds) {
        // Already completed.
        if (completedIds.contains(scenario.id())) {
            return ScenarioStatus.DONE;
        }
        // Open if the one before it is completed. The first has none before it, so it is always open.
        boolean open = catalog.previousOf(scenario)
                .map(previous -> completedIds.contains(previous.id()))
                .orElse(true);
        return open ? ScenarioStatus.OPEN : ScenarioStatus.LOCKED;
    }

    /**
     * The guard for anything that shows or changes a scenario.
     *
     * @return the scenario's status, which is open or done
     * @throws ApiException 403 {@code SCENARIO_LOCKED} if the previous scenario is not completed
     */
    @Transactional(readOnly = true)
    public ScenarioStatus requireUnlocked(long userId, Scenario scenario) {
        ScenarioStatus status = status(scenario, completedScenarioIds(userId));
        if (status == ScenarioStatus.LOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SCENARIO_LOCKED", "Finish the previous scenario first.");
        }
        return status;
    }

    /** The user's row for a scenario without locking it, or empty if they have not started it. */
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
        // Make sure the row exists. If it already does, nothing changes.
        progress.insertIfAbsent(userId, scenario.id(), scenario.start());
        // Read it with a lock that lasts until the transaction ends.
        return progress.findForUpdate(userId, scenario.id());
    }

    /**
     * Finishes a run through the scenario and returns the XP it earned, which is 0 for a replay. The user is
     * then back at the first step, ready to play again.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int finish(long userId, ScenarioProgress locked, Scenario scenario, int totalHintCost) {
        // Back to the first step, whether this was the first run or a replay.
        locked.moveTo(scenario.start());
        // A replay earns nothing and changes no XP.
        if (locked.isCompleted()) {
            return 0;
        }
        // First completion: fix the XP on the row.
        int xp = XpRules.scenarioXp(totalHintCost);
        locked.complete(xp);
        // Award the scenario's skill. Two scenarios may teach the same one, so it may already be there.
        skills.insertIfAbsent(userId, scenario.skill(), scenario.id());
        return xp;
    }

    /** Whether the user must pass the lesson's quick check before answering this step. */
    @Transactional(readOnly = true)
    public boolean needsLesson(long userId, Scenario scenario, String stepId) {
        return stepId.equals(scenario.firstStepAfterLesson())
                && !quizPasses.existsByUserIdAndLessonId(userId, scenario.lessonId());
    }

    /** The progress page: total XP, level, completed scenarios and skills. */
    @Transactional(readOnly = true)
    public ProgressView summary(long userId) {
        // Oldest completion first.
        List<ScenarioProgress> completed = progress.findCompleted(userId);
        // XP is added up from the completions on every request, so it cannot drift from them.
        int totalXp = completed.stream().mapToInt(ScenarioProgress::xpEarned).sum();
        // A scenario may have been removed from the content since it was completed. Its XP still counts.
        Set<String> known = catalog.scenarios().stream().map(Scenario::id).collect(Collectors.toSet());
        // The level is worked out from the total and is not stored.
        return new ProgressView(
                totalXp,
                XpRules.level(totalXp),
                completed.stream()
                        // Only scenarios that still exist can be listed, because the title comes from the content.
                        .filter(done -> known.contains(done.scenarioId()))
                        .map(done -> new ProgressView.CompletedScenario(
                                done.scenarioId(),
                                catalog.scenario(done.scenarioId()).title(),
                                done.xpEarned(),
                                done.completedAt()))
                        .toList(),
                // Skills in the order they were earned.
                skills.findByUserIdOrderByEarnedAt(userId).stream().map(SkillEarned::skill).toList());
    }
}
