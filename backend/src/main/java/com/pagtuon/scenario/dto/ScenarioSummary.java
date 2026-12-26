package com.pagtuon.scenario.dto;

import com.pagtuon.content.domain.Difficulty;
import com.pagtuon.content.domain.Message;
import com.pagtuon.progress.domain.ScenarioStatus;

/** {@code opening} is the first message of the scenario, which shows what it is about. */
public record ScenarioSummary(
        String id, String title, String skill, Difficulty difficulty, int xp, ScenarioStatus status,
        Message opening) {
}
