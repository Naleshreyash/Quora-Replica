package com.Quora.quora.question;



import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionDownvoteKey implements Serializable {

    @Column(name = "question_id")
    private Long questionId;

    @Column(name = "user_id")
    private Long userId;
}