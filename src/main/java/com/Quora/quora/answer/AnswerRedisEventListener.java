package com.Quora.quora.answer;

import com.Quora.quora.Util.RedisZSetService;
import com.Quora.quora.feed.FeedRedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnswerRedisEventListener {

    // ✅ FIX 1: All dependencies are private final (Constructor Injection)
    private final AnswerRepository answerRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedisZSetService redisZSetService;

    // --- Events ---

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAnswerPosted(AnswerPostedEvent event) {
        String answerId = event.answerId().toString();
        // New posts start with a small boost
        updateGlobalTrending(answerId, 1.0);
        updateTopicTrending(answerId, 1.0);
    }

    @Async
    @EventListener
    public void handleAnswerFetched(AnswerFetchedEvent event) {
        // Small bump for views
        event.ansId().forEach(a -> {
            updateGlobalTrending(a.toString(), 0.1);
            updateTopicTrending(a.toString(), 0.1);
        });
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAnswerUpvoted(AnswerUpvotedEvent event) {
        double delta = 3.0 * event.voterInfluence();
        updateGlobalTrending(event.answerId().toString(), delta);
        updateTopicTrending(event.answerId().toString(), delta);
    }

    @Async
    @EventListener
    public void handleAnswerRemoveUpvoted(AnswerUpvoteRemovedEvent event) {
        double delta = -3.0 * event.voterInfluence();
        updateGlobalTrending(event.answerId().toString(), delta);
        updateTopicTrending(event.answerId().toString(), delta);
    }

    @Async
    @EventListener
    public void handleAnswerDownvoted(AnswerDownvotedEvent event) {
        double delta = -2.0 * event.voterInfluence();
        updateGlobalTrending(event.answerId().toString(), delta);
        updateTopicTrending(event.answerId().toString(), delta);
    }

    @Async
    @EventListener
    public void handleAnswerRemoveDownvoted(AnswerDownvoteRemovedEvent event) {
        double delta = 2.0 * event.voterInfluence();
        updateGlobalTrending(event.answerId().toString(), delta);
        updateTopicTrending(event.answerId().toString(), delta);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAnswerDelete(AnswerDeleteEvent event) {
        String answerId = event.ansId().toString();

        // A. Remove from Global ZSets
        redisZSetService.remove(FeedRedisKeys.TRENDING_24H, answerId);
        redisZSetService.remove(FeedRedisKeys.TRENDING_7D, answerId);
        redisZSetService.remove(FeedRedisKeys.TRENDING_30D, answerId);

        // B. Remove from Topic ZSets
        Set<String> topicIds = getTopicsWithCache(event.ansId());
        for (String topicId : topicIds) {
            String key = String.format(FeedRedisKeys.TOPIC_TRENDING_KEY_TEMPLATE, Long.parseLong(topicId));
            redisZSetService.remove(key, answerId);
        }

        // C. Delete the Cache Metadata
        String cacheKey = String.format(FeedRedisKeys.ANSWER_TOPICS_KEY_TEMPLATE, Long.parseLong(answerId));
        stringRedisTemplate.delete(cacheKey);
    }

    // =========================================================
    // HELPER: DRY Logic for Updates
    // =========================================================

    private void updateGlobalTrending(String answerId, double delta) {
        // Update 24H
        redisZSetService.incrementScore(FeedRedisKeys.TRENDING_24H, answerId, delta);
        // ✅ Uses Lua Safe Expire
        redisZSetService.expire(FeedRedisKeys.TRENDING_24H, 1, TimeUnit.DAYS);

        // Update 7D
        redisZSetService.incrementScore(FeedRedisKeys.TRENDING_7D, answerId, delta);
        redisZSetService.expire(FeedRedisKeys.TRENDING_7D, 7, TimeUnit.DAYS);

        // Update 30D
        redisZSetService.incrementScore(FeedRedisKeys.TRENDING_30D, answerId, delta);
        redisZSetService.expire(FeedRedisKeys.TRENDING_30D, 30, TimeUnit.DAYS);
    }

    private void updateTopicTrending(String answerIdStr, double delta) {
        Long answerId = Long.parseLong(answerIdStr);

        Set<String> topicIds = getTopicsWithCache(answerId);

        for (String topicId : topicIds) {
            String key = String.format(FeedRedisKeys.TOPIC_TRENDING_KEY_TEMPLATE, Long.parseLong(topicId));

            redisZSetService.incrementScore(key, answerIdStr, delta);
            // ✅ Uses Lua Safe Expire
            redisZSetService.expire(key, FeedRedisKeys.TRENDING_TTL_DAYS, TimeUnit.DAYS);
        }
    }

    // =========================================================
    // HELPER: Cache-Aside Logic
    // =========================================================

    private Set<String> getTopicsWithCache(Long answerId) {
        String key = String.format(FeedRedisKeys.ANSWER_TOPICS_KEY_TEMPLATE, answerId);

        // 1. Try Redis
        Set<String> cachedTopics = stringRedisTemplate.opsForSet().members(key);
        if (cachedTopics != null && !cachedTopics.isEmpty()) {
            return cachedTopics;
        }

        // 2. Fallback to DB
        Set<Long> dbTopicIds = answerRepository.findTopicIdsByAnswerId(answerId);
        if (dbTopicIds.isEmpty()) return Collections.emptySet();

        // 3. Populate Redis
        String[] ids = dbTopicIds.stream().map(String::valueOf).toArray(String[]::new);
        stringRedisTemplate.opsForSet().add(key, ids);

        // 🚨 CRITICAL FIX HERE 🚨
        // ❌ OLD: stringRedisTemplate.expire(key, ...); // <-- This would CRASH
        // ✅ NEW: Use the safe wrapper you added to RedisZSetService
        redisZSetService.expire(key, FeedRedisKeys.TOPIC_CACHE_TTL_DAYS, TimeUnit.DAYS);

        return dbTopicIds.stream().map(String::valueOf).collect(Collectors.toSet());
    }
}