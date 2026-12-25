package com.pagtuon.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

@Entity
@Table(name = "quiz_passes")
@IdClass(QuizPass.Key.class)
class QuizPass {

    record Key(Long userId, String lessonId) implements Serializable {
    }

    @Id
    private Long userId;

    @Id
    private String lessonId;

    @Column(insertable = false, updatable = false)
    private Instant passedAt;

    protected QuizPass() {
    }

    String lessonId() {
        return lessonId;
    }
}
