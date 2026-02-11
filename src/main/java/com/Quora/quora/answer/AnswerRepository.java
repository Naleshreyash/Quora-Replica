package com.Quora.quora.answer;

import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public interface AnswerRepository extends JpaRepository<Answer,Long> {

    @Modifying
    @Transactional // Required for update/delete queries
    @Query("UPDATE Answer a SET a.viewCount = a.viewCount + 1 WHERE a.id = :id")
    void incrementViewCount(@Param("id") Long id);


    // 1. POPULAR ANSWERS (High Upvotes) in User's Topics
    @Query("""
        SELECT a FROM Answer a
        JOIN a.question q
        JOIN q.topics t
        WHERE t.id IN :topicIds
        AND a.createdAt > :cutoffDate
        ORDER BY (a.upvoteCount - a.downvoteCount) DESC
    """)
    List<Answer> findPopularAnswersInTopics(@Param("topicIds") Set<Long> topicIds,
                                            @Param("cutoffDate") LocalDateTime cutoff,
                                            Pageable pageable);

    // 2. RECENT ANSWERS (Fresh) in User's Topics
    @Query("""
        SELECT a FROM Answer a
        JOIN a.question q
        JOIN q.topics t
        WHERE t.id IN :topicIds
        ORDER BY a.createdAt DESC
    """)
    List<Answer> findRecentAnswersInTopics(@Param("topicIds") Set<Long> topicIds,
                                           Pageable pageable);

    @Query("SELECT a FROM Answer a WHERE a.question.id = :questionId " +
            "ORDER BY (a.upvoteCount - a.downvoteCount) DESC, a.createdAt DESC, a.id DESC")
    Page<Answer> findTopAnswers(@Param("questionId") Long questionId, Pageable pageable);

    @Query("SELECT a FROM Answer a WHERE a.question.id = :questionId ORDER BY a.createdAt DESC, a.id DESC")
    Page<Answer> findRecentAnswers(@Param("questionId") Long questionId, Pageable pageable);


    @Query("""
            SELECT t.id
             FROM Answer a
            JOIN a.question q
            JOIN q.topics t
            WHERE a.id= :answer_id
            """)
    Set<Long> findTopicIdsByAnswerId(@Param("answer_id") Long answerId);

//@Query("SELECT t.id FROM Answer a JOIN a.question q JOIN q.topics t WHERE a.id = :answerId")
//    Set<Long> findTopicIdsByAnswerId(@Param("answerId") Long answerId);
@Query(value = """
        SELECT a.id 
        FROM answers a
        INNER JOIN questions q ON a.question_id = q.id
        INNER JOIN question_topics qt ON q.id = qt.question_id
        WHERE qt.topic_id IN (
            SELECT topic_id FROM user_followed_topics WHERE user_id = :userId
        )
        GROUP BY a.id
        ORDER BY a.upvote_count DESC
        LIMIT :limit OFFSET :offset
    """, nativeQuery = true)
List<Long> findPersonalizedFeedIds(
        @Param("userId") Long userId,
        @Param("limit") int limit,
        @Param("offset") int offset
);


    @Query(value = """
            select  a.id
            from answers a
            inner join questions q on a.question_id = q.id
            inner join question_topics qt on q.id = qt.question_id
            where qt.topic_id in(
            select topic_id from user_followed_topics where user_id = :userId
            )
            GROUP BY a.id
            order by a.created_at desc
            limit :limit
            """,nativeQuery = true)
    List<Long> findRecentIdsByTopic(@Param("userId") Long userId,@Param("limit") int limit);



    @Query(value = """
            select a.id
            from answers a
            order by a.created_at desc
            limit :limit
            """,nativeQuery = true)
    List<Long> findGlobalRecentIds(@Param("limit") int limit);





    @EntityGraph(attributePaths = {
            "question",
            "author",
            "author.defaultCredential",
            "author.credentials"
    })
    List<Answer> findAllByIdIn(List<Long> ids);
}
