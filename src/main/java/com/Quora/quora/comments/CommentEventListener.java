package com.Quora.quora.comments;


import com.Quora.quora.Util.RedisZSetService;
import com.Quora.quora.answer.RedisStatsService;
import com.Quora.quora.comments.CommentAddedEvent;
import com.Quora.quora.comments.CommentDeletedEvent;
import com.Quora.quora.comments.CommentVotedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class CommentEventListener {

    private final RedisZSetService redisZSetService;
    private final RedisStatsService redisStatsService;

    private static final String COMMENT_RANK_KEY = "answer:%d:comments:rank";
    private static final String STATS_COMMENT_COUNT = "commentCount";
    private static final int CACHE_TTL = 60; // Seconds

    // 1. HANDLE ADD
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCommentAdded(CommentAddedEvent event) {
        // Increment Global Count
        redisStatsService.incrementCount(event.answerId(), STATS_COMMENT_COUNT, 1);

        // If Root, Add to Ranking (Score starts at 0)
        if (event.isRoot()) {
            String key = String.format(COMMENT_RANK_KEY, event.answerId());
            redisZSetService.add(key, event.commentId().toString(), 0.0);
            redisZSetService.expire(key, CACHE_TTL, TimeUnit.SECONDS);
        }
    }

    // 2. HANDLE DELETE
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCommentDeleted(CommentDeletedEvent event) {
        redisStatsService.incrementCount(event.answerId(), STATS_COMMENT_COUNT, -1);

        if (event.isRoot()) {
            String key = String.format(COMMENT_RANK_KEY, event.answerId());
            redisZSetService.remove(key, event.commentId().toString());
        }
    }

    // 3. HANDLE UPVOTE (Fixing the ranking staleness issue)
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCommentVoted(CommentVotedEvent event) {
        // Only update rank for root comments (optional check, but ZINCRBY handles missing members gracefully)
        String key = String.format(COMMENT_RANK_KEY, event.answerId());

        // Adjust score (e.g., +1.0 or -1.0)
        redisZSetService.incrementScore(key, event.commentId().toString(), event.influenceDelta());
        redisZSetService.expire(key, CACHE_TTL, TimeUnit.SECONDS);
    }
}