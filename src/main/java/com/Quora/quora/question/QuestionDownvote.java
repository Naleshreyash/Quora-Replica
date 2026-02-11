package com.Quora.quora.question;



import com.Quora.quora.question.Question;
import com.Quora.quora.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "question_downvotes")
@Getter
@Setter
@NoArgsConstructor
public class QuestionDownvote {

    @EmbeddedId
    private QuestionDownvoteKey id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("questionId") // Maps to key.questionId
    @JoinColumn(name = "question_id")
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId") // Maps to key.userId
    @JoinColumn(name = "user_id")
    private User user;

    @CreationTimestamp
    private LocalDateTime votedAt;

    public QuestionDownvote(Question question, User user) {
        this.question = question;
        this.user = user;
        this.id = new QuestionDownvoteKey(question.getId(), user.getId());
    }
}