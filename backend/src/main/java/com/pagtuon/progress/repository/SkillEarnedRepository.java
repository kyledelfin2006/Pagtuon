package com.pagtuon.progress.repository;

import com.pagtuon.progress.domain.SkillEarned;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface SkillEarnedRepository extends Repository<SkillEarned, SkillEarned.Key> {

    List<SkillEarned> findByUserIdOrderByEarnedAt(long userId);

    /** Records an earned skill. Does nothing if the user already has it, keeping the first date. */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO skills_earned (user_id, skill, scenario_id) VALUES (:userId, :skill, :scenarioId)
            ON CONFLICT (user_id, skill) DO NOTHING""")
    void insertIfAbsent(long userId, String skill, String scenarioId);
}
