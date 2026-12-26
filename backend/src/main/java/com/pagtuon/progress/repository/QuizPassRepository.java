package com.pagtuon.progress.repository;

import com.pagtuon.progress.domain.QuizPass;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface QuizPassRepository extends Repository<QuizPass, QuizPass.Key> {

    boolean existsByUserIdAndLessonId(long userId, String lessonId);

    List<QuizPass> findByUserId(long userId);

    /** Records a passed quick check. Does nothing if the user already passed it. */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO quiz_passes (user_id, lesson_id) VALUES (:userId, :lessonId)
            ON CONFLICT (user_id, lesson_id) DO NOTHING""")
    void insertIfAbsent(long userId, String lessonId);
}
