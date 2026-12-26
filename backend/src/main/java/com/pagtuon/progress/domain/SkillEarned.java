package com.pagtuon.progress.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

@Entity
@Table(name = "skills_earned")
@IdClass(SkillEarned.Key.class)
public class SkillEarned {

    public record Key(Long userId, String skill) implements Serializable {
    }

    @Id
    private Long userId;

    @Id
    private String skill;

    private String scenarioId;

    @Column(insertable = false, updatable = false)
    private Instant earnedAt;

    protected SkillEarned() {
    }

    public String skill() {
        return skill;
    }
}
