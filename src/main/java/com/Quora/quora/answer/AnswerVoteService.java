package com.Quora.quora.answer;

import com.Quora.quora.user.User;
import com.Quora.quora.user.UserInfluenceService;
import com.Quora.quora.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AnswerVoteService {

    private final AnswerRepository answerRepo;
    private final AnswerVoteRepository voteRepo;
    private final UserRepository userRepo;
    private final UserInfluenceService userInfluenceService;
    private final ApplicationEventPublisher eventPublisher;


    private final RedisStatsService redisStatsService;
    private final StringRedisTemplate stringRedisTemplate;


    private static final String ANSWER_KEY_PREFIX = "answer:";
    private static final String STATS_KEY_SUFFIX = ":stats";
    private static final String ANSWER_COUNT = "answerCount";
    private static final String UPVOTE_COUNT = "upVoteCount";
    private static final String DOWNVOTE_COUNT = "downVoteCount";
    private static final String COMMENT_COUNT = "commentCount";
    private static final String VIEW_COUNT = "viewCount";
    private static final String QUESTION_KEY_PREFIX = "question:";
    private static final String USER_KEY_PREFIX = "user:";
    private static final String USER_KEY_SUFFIX = ":stats";
    private static final String INFLUENCE_SCORE = "influenceScore";


    @Transactional
    public void upvoteAnswer(Long answerId, Long userId) {
        handleVote(answerId, userId, VoteStatus.UPVOTE);
    }


    @Transactional
    public void downvoteAnswer(Long answerId, Long userId) {
        handleVote(answerId, userId, VoteStatus.DOWNVOTE);
    }

    private void handleVote(Long answerId, Long userId, VoteStatus targetStatus) {
        if (!answerRepo.existsById(answerId)) {
            throw new IllegalArgumentException("Answer not found: " + answerId);
        }
        if (!userRepo.existsById(userId)) {
            throw new IllegalArgumentException("User not found: " + userId);
        }
        // here we would have exception logic later
        double voterInfluence = userInfluenceService
                .getInfluence(userId);
        // 1. Check if a vote already exists using the User/Answer pair
        Optional<AnswerVote> existingVoteOpt = voteRepo.findByAnswerIdAndUserId(answerId, userId);
        String answerKey = ANSWER_KEY_PREFIX + answerId;
        String answerStatsKey = answerKey + STATS_KEY_SUFFIX;

        if (existingVoteOpt.isPresent()) {
            AnswerVote vote = existingVoteOpt.get();

            if (vote.getAnswerVote() == targetStatus) {
                // SCENARIO A: Same button clicked twice -> REMOVE VOTE (Toggle to Neutral)
                voteRepo.delete(vote);

                // Adjust count: Undo the previous action
                if (targetStatus == VoteStatus.UPVOTE) {

                    redisStatsService.incrementCount(answerId, UPVOTE_COUNT, -1);

                    eventPublisher.publishEvent(
                            new AnswerUpvoteRemovedEvent(answerId,voterInfluence)
                    );

                } else {
                    redisStatsService.incrementCount(answerId, DOWNVOTE_COUNT, -1);
                    eventPublisher.publishEvent(
                            new AnswerDownvoteRemovedEvent(answerId, voterInfluence)
                    );

                }
            } else {
                // SCENARIO B: Switch Sides (e.g., Upvote -> Downvote)
                VoteStatus oldStatus = vote.getAnswerVote();
                vote.setAnswerVote(targetStatus); // Update the existing row
                voteRepo.save(vote);

                // Adjust counts: Undo old, Apply new
                if (targetStatus == VoteStatus.UPVOTE) {
                    // Switch Down -> Up
                    redisStatsService.incrementCount(answerId, UPVOTE_COUNT, 1);
                    redisStatsService.incrementCount(answerId, DOWNVOTE_COUNT, -1);

                    eventPublisher.publishEvent(
                            new AnswerUpvotedEvent(
                                    answerId,
                                    voterInfluence
                            )
                    );
                    eventPublisher.publishEvent(
                            new AnswerDownvoteRemovedEvent(answerId, voterInfluence)
                    );

                } else {
                    // Switch Up -> Down

                    redisStatsService.incrementCount(answerId, DOWNVOTE_COUNT, 1);
                    redisStatsService.incrementCount(answerId, UPVOTE_COUNT, -1);

                    eventPublisher.publishEvent(
                            new AnswerDownvotedEvent(
                                    answerId,
                                    voterInfluence
                            )
                    );
                    eventPublisher.publishEvent(
                            new AnswerUpvoteRemovedEvent(answerId, voterInfluence)
                    );
                }
            }
        } else {
            // SCENARIO C: New Vote (Neutral -> Voted)
            AnswerVote newVote = AnswerVote.builder()
                    .answer(answerRepo.getReferenceById(answerId))
                    .user(userRepo.getReferenceById(userId))
                    .answerVote(targetStatus)
                    .build();
            voteRepo.save(newVote);
            // Adjust count: Apply new
            if (targetStatus == VoteStatus.UPVOTE) {
                redisStatsService.incrementCount(answerId, UPVOTE_COUNT, 1);
                eventPublisher.publishEvent(
                        new AnswerUpvotedEvent(
                                answerId,
                                voterInfluence
                        )
                );
            } else {
                redisStatsService.incrementCount(answerId, DOWNVOTE_COUNT, 1);
                eventPublisher.publishEvent(
                        new AnswerDownvotedEvent(
                                answerId,
                                voterInfluence
                        )
                );
            }
        }
        redisStatsService.expire(answerId, 1, TimeUnit.DAYS);
    }
}