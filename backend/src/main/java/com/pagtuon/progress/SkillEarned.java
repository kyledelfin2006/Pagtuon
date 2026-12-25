package com.pagtuon.progress;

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
class SkillEarned {

    record Key(Long userId, String skill) implements Serializable {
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

    String skill() {
        return skill;
    }
}
