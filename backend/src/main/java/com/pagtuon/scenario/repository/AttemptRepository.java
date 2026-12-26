package com.pagtuon.scenario.repository;

import com.pagtuon.scenario.domain.Attempt;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface AttemptRepository extends Repository<Attempt, Long> {

    Attempt save(Attempt attempt);

    /** Counting from the last correct answer makes the count start again when a scenario is replayed. */
    @Query("""
            SELECT count(a) FROM Attempt a
            WHERE a.userId = :userId AND a.scenarioId = :scenarioId AND a.stepId = :stepId AND a.correct = false
              AND a.id > (SELECT coalesce(max(b.id), 0) FROM Attempt b
                          WHERE b.userId = :userId AND b.scenarioId = :scenarioId AND b.stepId = :stepId
                            AND b.correct = true)""")
    long countWrongSinceLastCorrect(long userId, String scenarioId, String stepId);
}
