package com.Quora.quora.question;

import com.Quora.quora.answer.Answer;
import com.Quora.quora.topic.Topic;
import com.Quora.quora.user.User;
import jakarta.persistence.*;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "questions")
@Builder
@NoArgsConstructor
@Getter
@Setter
@AllArgsConstructor
// 1. When repository.delete(id) is called, run this UPDATE instead
@SQLDelete(sql = "UPDATE questions SET deleted_at = NOW() WHERE id = ?")
// 2. Automatically filter out deleted rows in ALL select queries
@SQLRestriction("deleted_at IS NULL")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String title; // The actual question text

    @Column(columnDefinition = "TEXT")
    private String description; // Optional details

    @CreationTimestamp
    private LocalDateTime createdAt;

   @Column(nullable = false)
    private Long answerCount=0L;
    // Relationships

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User author;
    @UpdateTimestamp
    private LocalDateTime updatedAt;
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Answer> answers;
    private LocalDateTime deletedAt = null;
    @Column(columnDefinition = "integer default 0")
    private int downvoteCount = 0;
    // A question can have multiple tags (Topics)
    @ManyToMany
    @JoinTable(
            name = "question_topics",
            joinColumns = @JoinColumn(name = "question_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_id")
    )
    private Set<Topic> topics;
}