package com.pagtuon.progress.dto;

import java.time.Instant;
import java.util.List;

public record ProgressView(
        int totalXp, int level, List<CompletedScenario> completedScenarios, List<String> skills) {

    public record CompletedScenario(String id, String title, int xpEarned, Instant completedAt) {
    }
}
