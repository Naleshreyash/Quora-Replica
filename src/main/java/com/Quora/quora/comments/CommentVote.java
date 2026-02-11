package com.Quora.quora.comments;



import com.Quora.quora.answer.Answer;
import com.Quora.quora.answer.VoteStatus;
import com.Quora.quora.user.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "comment_votes", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "comment_id"}) // Critical: Prevents double voting
})
@Getter
@Setter
@AllArgsConstructor
@Builder
@NoArgsConstructor
public class CommentVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id", nullable = false)
    private Comment comment;

    // You could add an Enum here for UPVOTE/DOWNVOTE if you want both
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoteStatus commentVoteStatus;
}

