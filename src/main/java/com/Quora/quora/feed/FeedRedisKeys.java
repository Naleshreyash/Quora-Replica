package com.Quora.quora.feed;

public final class FeedRedisKeys {

    public static final String TRENDING_24H = "trending:answer:24h";
    public static final String TRENDING_7D  = "trending:answer:7d";
    public static final String TRENDING_30D = "trending:answer:30d";
    public static final String TOPIC_TRENDING_KEY_TEMPLATE = "trending:topic:%d";
    public static final String ANSWER_TOPICS_KEY_TEMPLATE = "answer:%d:topics"; // New Key
    public static final int TRENDING_TTL_DAYS = 7;
    public static final int TOPIC_CACHE_TTL_DAYS = 30;
    public static String topicTrending7d(Long topicId) {
        return "trending:topic:" + topicId + ":7d";
    }

    public static String userFollowingFeed(Long userId) {
        return "feed:user:" + userId + ":following";
    }

    private FeedRedisKeys() {}
}
