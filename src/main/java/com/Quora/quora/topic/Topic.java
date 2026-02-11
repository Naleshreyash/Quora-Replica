package com.Quora.quora.topic;

import com.Quora.quora.question.Question;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "topics", indexes = {
        // Index 1: Optimize "Most Searched" (Search by name -> Order by followers)
        @Index(name = "idx_topic_name_followers", columnList = "name, followerCount DESC"),

        // Index 2: Optimize "Trending" (Search by name -> Order by trending score)
        @Index(name = "idx_topic_name_trending", columnList = "name, trendingScore DESC"),

        // Index 3: Optimize exact slug lookup (for URL navigation: quora.com/topic/java)
        @Index(name = "idx_topic_slug", columnList = "slug")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name; // e.g., "Java", "Fintech"

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    // --- Metrics for Sorting & Search ---

    // Metric 1: Popularity (Most Searched proxy)
    // Updated via EventListener when a User follows a topic.
    @Column(nullable = false)
    private int followerCount = 0;

    // Metric 2: Content Volume
    // Updated via EventListener when a Question is created.
    @Column(nullable = false)
    private int questionCount = 0;

    // Metric 3: Trending Score
    // Definition: (Recent Questions + Recent Answers) in the last X hours.
    // NOTE: This field must be updated by a Scheduled Job (e.g., every hour),
    // not in real-time, to avoid locking the row constantly.
    @Column(nullable = false)
    private int trendingScore = 0;

    // --- Relationships ---

    // @JsonIgnore prevents infinite recursion if you ever return Entity directly (though you should use DTOs)
    @JsonIgnore
    @ManyToMany(mappedBy = "topics", fetch = FetchType.LAZY)
    private List<Question> questions;
}