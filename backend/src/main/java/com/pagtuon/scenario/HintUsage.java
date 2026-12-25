package com.pagtuon.scenario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A hint the user has asked for, and what it cost. */
@Entity
@Table(name = "hint_usage")
class HintUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String scenarioId;
    private String stepId;
    private int hintLevel;
    private int cost;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    protected HintUsage() {
    }

    HintUsage(long userId, String scenarioId, String stepId, int hintLevel, int cost) {
        this.userId = userId;
        this.scenarioId = scenarioId;
        this.stepId = stepId;
        this.hintLevel = hintLevel;
        this.cost = cost;
    }

    String stepId() {
        return stepId;
    }

    int hintLevel() {
        return hintLevel;
    }

    int cost() {
        return cost;
    }
}
