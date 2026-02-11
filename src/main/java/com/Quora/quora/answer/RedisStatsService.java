package com.Quora.quora.answer;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RedisStatsService {

    private final StringRedisTemplate stringRedisTemplate;

    /*public RedisStatsService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }*/

    private static final String ANSWER_KEY_PREFIX = "answer:";
    private static final String STATS_KEY_SUFFIX = ":stats";
    private static final String ANSWER_COUNT = "answerCount";
    private static final String UPVOTE_COUNT = "upVoteCount";
    private static final String DOWNVOTE_COUNT = "downVoteCount";
    private static final String COMMENT_COUNT = "commentCount";
    private static final String VIEW_COUNT = "viewCount";
    private static final String QUESTION_KEY_PREFIX = "question:";
    private static final String USER_KEY_PREFIX="user:";
    private static final String USER_KEY_SUFFIX=":stats";
    private static final String INFLUENCE_SCORE="influenceScore";

    /* --------------------------------------------------
       ADD or UPDATE score
       -------------------------------------------------- */
    public void incrementCount(Long id, String HashKey, int value) {
        String answerStatsKey=ANSWER_KEY_PREFIX+id+STATS_KEY_SUFFIX;
        Long count = stringRedisTemplate.opsForHash()
                .increment(answerStatsKey, HashKey, value);
        if( count<0){
            stringRedisTemplate.opsForHash()
                    .increment(answerStatsKey, HashKey, 0);
        }
    }

    /* --------------------------------------------------
       ADD with explicit score
       -------------------------------------------------- */
    public void put(Long id, String HashKey, int value) {
        String answerStatsKey=ANSWER_KEY_PREFIX+id+STATS_KEY_SUFFIX;
        stringRedisTemplate.opsForHash()
                .putIfAbsent(answerStatsKey, HashKey, value);
    }

    /* --------------------------------------------------
       REMOVE member
       -------------------------------------------------- */
    public void remove(String key) {
        stringRedisTemplate.delete(key);
    }



    /* --------------------------------------------------
       TTL safety
       -------------------------------------------------- */
    public void expire(Long id, long time, TimeUnit unit) {
        String answerStatsKey = ANSWER_KEY_PREFIX + id + STATS_KEY_SUFFIX;

        // Convert to seconds (Redis EXPIRE uses seconds)
        long seconds = unit.toSeconds(time);
        if (seconds <= 0) seconds = 1;
        // Define the Lua script
        // "redis.call" executes the command directly on the server
        String scriptText = "return redis.call('EXPIRE', KEYS[1], ARGV[1])";

        DefaultRedisScript<Boolean> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(scriptText);
        redisScript.setResultType(Boolean.class);

        // Execute
        stringRedisTemplate.execute(
                redisScript,
                Collections.singletonList(answerStatsKey), // KEYS[1]
                String.valueOf(seconds)                    // ARGV[1]
        );
    }
}
