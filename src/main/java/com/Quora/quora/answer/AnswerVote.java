package com.Quora.quora.answer;



import com.Quora.quora.user.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "answer_votes", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "answer_id"}) // Critical: Prevents double voting
})
@Getter
@Setter
@AllArgsConstructor
@Builder
@NoArgsConstructor
public class AnswerVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answer_id", nullable = false)
    private Answer answer;

    // You could add an Enum here for UPVOTE/DOWNVOTE if you want both
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VoteStatus answerVote;
}