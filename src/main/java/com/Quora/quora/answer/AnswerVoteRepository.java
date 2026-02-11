package com.Quora.quora.answer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public interface AnswerVoteRepository extends JpaRepository<AnswerVote,Long> {
    Optional<AnswerVote> findByAnswerIdAndUserId(Long answerId, Long userId);


    @Query(value = """
            select v.answer_id, v.answer_vote
            from answer_votes v
            where v.user_id = :userId
            and v.answer_id in :answerIds
            """,nativeQuery = true)
    List<Object[]> findVotesForUserAndAnswers(@Param("userId") Long userId , @Param("answerIds") List<Long> answerIds);
}
