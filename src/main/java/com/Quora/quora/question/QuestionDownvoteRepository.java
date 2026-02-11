package com.Quora.quora.question;



import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionDownvoteRepository extends JpaRepository<QuestionDownvote, QuestionDownvoteKey> {

    // Fast check: "Did User 101 downvote Question 50?"
    // Returns true/false instantly (Index Scan)
    boolean existsById(QuestionDownvoteKey id);

    // Alternative if you prefer passing objects
    boolean existsByQuestionIdAndUserId(Long questionId, Long userId);
}