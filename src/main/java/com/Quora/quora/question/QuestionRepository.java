package com.Quora.quora.question;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface QuestionRepository extends JpaRepository<Question,Long> {

    @Query("""
        SELECT q FROM Question q
        JOIN q.topics t
        WHERE t.id IN :topicIds
        ORDER BY size(q.answers) DESC
    """)
    List<Question> findPopularQuestionsInTopics(@Param("topicIds") Set<Long> topicIds,
                                                Pageable pageable);

    // 4. RECENT QUESTIONS
    @Query("""
        SELECT q FROM Question q
        JOIN q.topics t
        WHERE t.id IN :topicIds
        ORDER BY q.createdAt DESC
    """)
    List<Question> findRecentQuestionsInTopics(@Param("topicIds") Set<Long> topicIds,
                                               Pageable pageable);
}
