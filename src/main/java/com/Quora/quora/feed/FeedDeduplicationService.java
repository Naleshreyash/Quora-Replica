package com.Quora.quora.feed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedDeduplicationService {

    private final RedissonClient redissonClient;

    // --- CONFIGURATION ---
    private static final int TOTAL_SHARDS = 256;
    private static final long EXPECTED_INSERTIONS_PER_SHARD = 1_000_000L;
    private static final double FALSE_POSITIVE_RATE = 0.01;
    private static final int TTL_DAYS = 14;

    public enum ContentType {
        ANSWER,
        QUESTION
    }

    // =================================================================
    // READ PATH: Filter out items the user has already seen
    // =================================================================
    public List<Long> filterNotSeen(Long userId, ContentType type, List<Long> candidateIds) {
        if (candidateIds == null || candidateIds.isEmpty()) return new ArrayList<>();

        RBloomFilter<String> bloomFilter = getBloomFilterForUser(userId);

        // ✅ CRITICAL FIX: Ensure initialization on the read path too.
        // tryInit only initializes if it hasn't been initialized yet.
        bloomFilter.tryInit(EXPECTED_INSERTIONS_PER_SHARD, FALSE_POSITIVE_RATE);

        List<Long> freshIds = new ArrayList<>();

        for (Long id : candidateIds) {
            String entryKey = generateEntryKey(userId, type, id);

            // Check existence
            if (!bloomFilter.contains(entryKey)) {
                freshIds.add(id);
            }
        }
        return freshIds;
    }

    // =================================================================
    // WRITE PATH: Client confirms these items were viewed
    // =================================================================
    public void markAsSeen(Long userId, ContentType type, List<Long> viewedIds) {
        if (viewedIds == null || viewedIds.isEmpty()) return;

        RBloomFilter<String> bloomFilter = getBloomFilterForUser(userId);

        // ✅ Initialize and set expiry if it's new
        boolean isNew = bloomFilter.tryInit(EXPECTED_INSERTIONS_PER_SHARD, FALSE_POSITIVE_RATE);
        if (isNew) {
            bloomFilter.expire(TTL_DAYS, TimeUnit.DAYS);
        }

        // Batch Add
        for (Long id : viewedIds) {
            String entryKey = generateEntryKey(userId, type, id);
            bloomFilter.add(entryKey);
        }
    }

    // =================================================================
    // HELPERS
    // =================================================================

    private RBloomFilter<String> getBloomFilterForUser(Long userId) {
        // Deterministic Sharding: User A always goes to Shard X
        int shardId = (int) (Math.abs(userId.hashCode()) % TOTAL_SHARDS);
        String redisKey = "feed:seen:shard:" + shardId;
        return redissonClient.getBloomFilter(redisKey);
    }

    private String generateEntryKey(Long userId, ContentType type, Long contentId) {
        // Format: "101:ANSWER:5005"
        // We MUST include userId because the shard is shared
        // We MUST include Type because Answer ID 101 != Question ID 101
        return userId + ":" + type.name() + ":" + contentId;
    }
}