package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.QuizQuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface QuizQuestionRepository extends JpaRepository<QuizQuestionEntity, UUID> {

    @Query("""
            SELECT qq FROM QuizQuestionEntity qq
            WHERE qq.quiz.id = :quizId
            ORDER BY qq.position
            """)
    List<QuizQuestionEntity> findByQuizId(UUID quizId);
}
