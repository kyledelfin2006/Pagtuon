package com.pagtuon.progress.repository;

import com.pagtuon.progress.domain.ScenarioProgress;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ScenarioProgressRepository extends Repository<ScenarioProgress, Long> {

    Optional<ScenarioProgress> findByUserIdAndScenarioId(long userId, String scenarioId);

    /** The user's completed scenarios, oldest first. A replay in progress stays in the list. */
    @Query("SELECT p FROM ScenarioProgress p WHERE p.userId = :userId AND p.xpEarned IS NOT NULL ORDER BY p.completedAt")
    List<ScenarioProgress> findCompleted(long userId);

    /**
     * Creates the row for a scenario the user is starting. Does nothing if it exists, so two simultaneous first
     * visits cannot create two.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO scenario_progress (user_id, scenario_id, current_step, status)
            VALUES (:userId, :scenarioId, :firstStep, 'IN_PROGRESS')
            ON CONFLICT (user_id, scenario_id) DO NOTHING""")
    void insertIfAbsent(long userId, String scenarioId, String firstStep);

    /** SELECT ... FOR UPDATE: other transactions that want this row wait until this one ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ScenarioProgress p WHERE p.userId = :userId AND p.scenarioId = :scenarioId")
    ScenarioProgress findForUpdate(long userId, String scenarioId);
}
