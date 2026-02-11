package com.Quora.quora.Util;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class RedisZSetService {

    private final StringRedisTemplate redisTemplate;

    public RedisZSetService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /* --------------------------------------------------
       ADD or UPDATE score
       -------------------------------------------------- */
    public void incrementScore(String key, String member, double delta) {
        Double score = redisTemplate.opsForZSet()
                .incrementScore(key, member, delta);
        if(score!=null && score<0){
            redisTemplate.opsForZSet()
                    .incrementScore(key,member,0.0);
        }
    }

    /* --------------------------------------------------
       ADD with explicit score
       -------------------------------------------------- */
    public void add(String key, String member, double score) {
        redisTemplate.opsForZSet()
                .add(key, member, score);
    }

    /* --------------------------------------------------
       REMOVE member
       -------------------------------------------------- */
    public void remove(String key, String member) {
        redisTemplate.opsForZSet()
                .remove(key, member);
    }

    /* --------------------------------------------------
       FETCH RANGE (high → low)
       -------------------------------------------------- */
    public Set<String> getTop(
            String key,
            long start,
            long end
    ) {
        return redisTemplate.opsForZSet()
                .reverseRange(key, start, end);
    }

    /* --------------------------------------------------
       TTL safety
       -------------------------------------------------- */
    public void expire(String key, long time, TimeUnit unit) {
        // 1. Convert to seconds (Redis uses seconds for EXPIRE)
        long seconds = unit.toSeconds(time);
        if (seconds <= 0) seconds = 1;

        // 2. The Script
        String scriptText = "return redis.call('EXPIRE', KEYS[1], ARGV[1])";

        DefaultRedisScript<Boolean> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(scriptText);
        redisScript.setResultType(Boolean.class);

        // 3. Execute directly
        redisTemplate.execute(
                redisScript,
                Collections.singletonList(key), // KEYS[1]
                String.valueOf(seconds)         // ARGV[1]
        );
    }
}
