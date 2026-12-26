package com.pagtuon.scenario.dto;

import com.pagtuon.content.domain.Evidence;
import com.pagtuon.content.domain.Message;
import com.pagtuon.progress.domain.ScenarioStatus;
import java.util.List;

/**
 * {@code currentStep} is null while the user still has to pass the quick check of {@code requiredLessonId}.
 * {@code stepNumber} is then the step that comes after the lesson. It counts from 1.
 * Messages and evidence hold nothing secret, so they are sent as they are in the content file.
 */
public record ScenarioView(
        String id,
        String title,
        String skill,
        int xp,
        ScenarioStatus status,
        List<Message> messages,
        List<Evidence> evidence,
        int stepNumber,
        int stepCount,
        StepView currentStep,
        String requiredLessonId,
        List<HintView> revealedHints) {
}
