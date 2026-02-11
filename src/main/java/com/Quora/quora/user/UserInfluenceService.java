package com.Quora.quora.user;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserInfluenceService {

    private final StringRedisTemplate redisTemplate;

    public UserInfluenceService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public double getInfluence(Long userId) {
        String key = "user:" + userId + ":stats";

        String val = (String) redisTemplate.opsForHash()
                .get(key, "influenceScore");

        if (val != null) {
            return Double.parseDouble(val);
        }

        // Fallback (cold cache)
        return 1.0;
    }
}
