package com.Quora.quora.comments;



import com.Quora.quora.answer.Answer;
import com.Quora.quora.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "comments", indexes = {
        // Fast lookup for the main feed
        @Index(name = "idx_comment_root", columnList = "answer_id, parent_comment_id"),
        // Fast lookup for replies
        @Index(name = "idx_comment_parent", columnList = "parent_comment_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String content;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private boolean isEdited;

    private  int upvoteCount=0;
    private  int downvoteCount=0;


    // --- Relationships ---

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answer_id", nullable = false)
    @ToString.Exclude
    private Answer answer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    private User author;



    // --- Threading Logic ---

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    @ToString.Exclude
    private Comment parentComment;

    // OPTIMIZATION 1: Denormalized Count
    // Instead of querying DB to check if replies exist, just check this number.
    @Column(columnDefinition = "integer default 0")
    private int replyCount = 0;

    // OPTIMIZATION 2: Root ID (Optional, but recommended for deep nesting)
    // Helps group entire sub-conversations together
    @Column(name = "root_comment_id")
    private Long rootCommentId;

    @OneToMany(mappedBy = "parentComment", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private List<Comment> replies = new ArrayList<>();
}