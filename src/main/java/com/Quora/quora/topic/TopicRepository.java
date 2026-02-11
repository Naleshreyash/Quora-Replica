package com.Quora.quora.topic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TopicRepository extends JpaRepository<Topic,Long> {
    boolean existsBySlug(String slug);


    @Query(value = """
            (
            SELECT id,name FROM topics
            WHERE name LIKE CONCAT(:prefix,'%')
            ORDER BY  follower_count DESC
            LIMIT 5
            )
            UNION
            (
            SELECT id,name FROM topics
            WHERE name LIKE CONCAT(:prefix,'%')
            ORDER BY trending_score DESC
            LIMIT 5
            )
            
            """,nativeQuery = true)
    List<TopicSummary> searchTopicHybrid(@Param("prefix") String prefix);


    Topic findTopicById(Long id);
}
