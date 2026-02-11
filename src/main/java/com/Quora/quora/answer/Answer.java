package com.Quora.quora.answer;



import com.Quora.quora.comments.Comment;
import com.Quora.quora.question.Question;
import com.Quora.quora.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "answers" ,uniqueConstraints = {
        @UniqueConstraint(name = "uq_usr_que",columnNames = {"question_id", "user_id"})
})
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content; // The answer text (Markdown/HTML)
    private String language;
    @CreationTimestamp
    private LocalDateTime createdAt;
    private Long credId;
    // Performance optimization: Store count here so we don't have to count the Vote table every time
    private Long commentsCount=0L;
    private Long upvoteCount = 0L;
    private Long downvoteCount = 0L;
    @Column(nullable = false)
    private long viewCount = 0;
    // Relationships

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User author;

    @OneToMany(mappedBy = "answer", cascade = CascadeType.ALL)
    private List<Comment> comments;
}
