package com.pagtuon.scenario.dto;

/** {@code xpEarned} stays null until the scenario is completed. {@code nextStepId} is null after the last step. */
public record AnswerResult(boolean correct, String feedback, Integer xpEarned, String nextStepId) {
}
