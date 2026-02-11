package com.Quora.quora.comments;

import com.Quora.quora.answer.VoteStatus;
import com.Quora.quora.comments.*;
import com.Quora.quora.user.UserInfluenceService;
import com.Quora.quora.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class CommentVoteService {

    private final CommentRepository commentRepo;
    private final CommentVoteRepository voteRepo;
    private final UserRepository userRepo;
    private final UserInfluenceService userInfluenceService;
    private final ApplicationEventPublisher eventPublisher;

    // We use StringRedisTemplate directly to ensure we target "comment:" keys
    private final StringRedisTemplate stringRedisTemplate;

    // CONSTANTS
    private static final String COMMENT_KEY_PREFIX = "comment:";
    private static final String STATS_KEY_SUFFIX = ":stats";
    private static final String UPVOTE_COUNT = "upVoteCount";
    private static final String DOWNVOTE_COUNT = "downVoteCount";

    @Transactional
    public void upvoteComment(Long commentId, Long userId) {
        handleVote(commentId, userId, VoteStatus.UPVOTE);
    }

    @Transactional
    public void downvoteComment(Long commentId, Long userId) {
        handleVote(commentId, userId, VoteStatus.DOWNVOTE);
    }

    private void handleVote(Long commentId, Long userId, VoteStatus targetStatus) {
        // 1. Fail Fast checks
        if (!commentRepo.existsById(commentId)) {
            throw new IllegalArgumentException("Comment not found: " + commentId);
        }
        if (!userRepo.existsById(userId)) {
            throw new IllegalArgumentException("User not found: " + userId);
        }



        // 2. Redis Key Setup: "comment:101:stats"
        String commentKey = COMMENT_KEY_PREFIX + commentId;
        String commentStatsKey = commentKey + STATS_KEY_SUFFIX;

        // 3. Check Existing Vote
        Optional<CommentVote> existingVoteOpt = voteRepo.findByCommentIdAndUserId(commentId, userId);

        if (existingVoteOpt.isPresent()) {
            CommentVote vote = existingVoteOpt.get();

            if (vote.getCommentVoteStatus() == targetStatus) {
                // --- SCENARIO A: Toggle Off (Remove Vote) ---
                voteRepo.delete(vote);

                // Undo Count & Publish Remove Event
                if (targetStatus == VoteStatus.UPVOTE) {
                    incrementRedisCount(commentStatsKey, UPVOTE_COUNT, -1);

                } else {
                    incrementRedisCount(commentStatsKey, DOWNVOTE_COUNT, -1);

                }
            } else {
                // --- SCENARIO B: Switch (Up -> Down or Down -> Up) ---
                vote.setCommentVoteStatus(targetStatus);
                voteRepo.save(vote);

                if (targetStatus == VoteStatus.UPVOTE) {
                    // Switch Down -> Up
                    incrementRedisCount(commentStatsKey, UPVOTE_COUNT, 1);
                    incrementRedisCount(commentStatsKey, DOWNVOTE_COUNT, -1);



                } else {
                    // Switch Up -> Down
                    incrementRedisCount(commentStatsKey, DOWNVOTE_COUNT, 1);
                    incrementRedisCount(commentStatsKey, UPVOTE_COUNT, -1);


                }
            }
        } else {
            // --- SCENARIO C: New Vote ---
            CommentVote newVote = CommentVote.builder()
                    .comment(commentRepo.getReferenceById(commentId))
                    .user(userRepo.getReferenceById(userId))
                    .commentVoteStatus(targetStatus)
                    .build();
            voteRepo.save(newVote);

            if (targetStatus == VoteStatus.UPVOTE) {
                incrementRedisCount(commentStatsKey, UPVOTE_COUNT, 1);

            } else {
                incrementRedisCount(commentStatsKey, DOWNVOTE_COUNT, 1);

            }
        }

        // Refresh TTL
        stringRedisTemplate.expire(commentStatsKey, 1, TimeUnit.DAYS);
    }

    // Helper to safely increment Redis Hash
    private void incrementRedisCount(String key, String field, long delta) {
        Long val = stringRedisTemplate.opsForHash().increment(key, field, delta);
        // Safety: ensure no negative counts (optional but cleaner UI)
        if (val < 0) {
            stringRedisTemplate.opsForHash().put(key, field, "0");
        }
    }
}