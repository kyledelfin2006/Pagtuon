package com.pagtuon.scenario.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One graded answer, right or wrong. */
@Entity
@Table(name = "attempts")
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String scenarioId;
    private String stepId;

    @JdbcTypeCode(SqlTypes.JSON)
    private String answerJson;

    private boolean correct;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    protected Attempt() {
    }

    public Attempt(long userId, String scenarioId, String stepId, String answerJson, boolean correct) {
        this.userId = userId;
        this.scenarioId = scenarioId;
        this.stepId = stepId;
        this.answerJson = answerJson;
        this.correct = correct;
    }
}
