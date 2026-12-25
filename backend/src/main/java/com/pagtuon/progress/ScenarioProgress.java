package com.pagtuon.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** One user's position in one scenario. There is at most one row for each pair. */
@Entity
@Table(name = "scenario_progress")
public class ScenarioProgress {

    enum Status {
        IN_PROGRESS,
        COMPLETED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String scenarioId;
    private String currentStep;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Integer xpEarned;

    @Column(insertable = false, updatable = false)
    private Instant startedAt;

    private Instant completedAt;

    protected ScenarioProgress() {
    }

    public String currentStep() {
        return currentStep;
    }

    public boolean isCompleted() {
        return status == Status.COMPLETED;
    }

    String scenarioId() {
        return scenarioId;
    }

    Integer xpEarned() {
        return xpEarned;
    }

    Instant completedAt() {
        return completedAt;
    }

    public void moveTo(String stepId) {
        currentStep = stepId;
    }

    /** Only the first completion counts. Afterwards the XP never changes. */
    void complete(int xp) {
        if (isCompleted()) {
            throw new IllegalStateException("Already completed");
        }
        status = Status.COMPLETED;
        xpEarned = xp;
        completedAt = Instant.now();
    }
}
