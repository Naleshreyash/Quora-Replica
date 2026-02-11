package com.Quora.quora.feed;

import com.Quora.quora.Util.RedisZSetService;
import com.Quora.quora.answer.AnswerRepository;
import com.Quora.quora.answer.AnswerResponseDto;
import com.Quora.quora.answer.AnswerService;
import com.Quora.quora.question.QuestionMetaDataDto;
import com.Quora.quora.question.QuestionService;
import com.Quora.quora.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedService {

    private final RedisZSetService redisZSetService;
    private final UserRepository userRepository;
    private final AnswerService answerService;
    private final QuestionService questionService;
    private final AnswerRepository answerRepository;

    // ✅ NEW: Deduplication Service
    private final FeedDeduplicationService deduplicationService;

    // --- KEYS ---
    private static final String GLOBAL_ANSWERS_KEY = "trending:global"; // Updated key name
    private static final String GLOBAL_QUESTIONS_KEY = "trending:questions";
    private static final String TOPIC_ANSWERS_KEY_TEMPLATE = "trending:topic:%d";

    // --- CONSTANTS ---
    private static final int ITEMS_PER_PAGE = 10;
    private static final int TARGET_TOPIC_ANSWERS = 7;
    private static final int TARGET_GLOBAL_ANSWERS = 2;
    private static final int TARGET_QUESTIONS = 1;
    private static final int TARGET_ANSWERS=9;
    // Safety Brake: Don't loop forever if user has seen EVERYTHING
    private static final int MAX_FETCH_ATTEMPTS = 3;

    // ==========================================================
    // PUBLIC API
    // ==========================================================
    public List<FeedItemDto> getFeed(Long userId, int pageNumber) {

        // ✅ 1. The Exclusion Set (Tracks uniqueness for THIS page)
        // prevents "Topic" answers from appearing again in "Global" section
        Set<Long> uniqueIdsInResponse = new HashSet<>();

        List<Long> finalTopicIds = new ArrayList<>();
        List<Long> finalGlobalIds = new ArrayList<>();
        List<Long> finalQuestionIds = new ArrayList<>();

        Set<Long> followedTopicIds = userRepository.findFollowedTopicIds(userId);
        boolean hasInterests = !followedTopicIds.isEmpty();

        // ======================================================
        // PHASE A: TOPIC BUCKET (Target: 7)
        // ======================================================
        if (hasInterests) {
            fillBucket(
                    userId,
                    finalTopicIds,
                    uniqueIdsInResponse, // Pass the exclusion set
                    TARGET_TOPIC_ANSWERS,
                    pageNumber,
                    (offset, limit) -> fetchTopicCandidates(followedTopicIds, offset, limit),
                    FeedDeduplicationService.ContentType.ANSWER
            );
        }

        // ======================================================
        // PHASE B: GLOBAL BUCKET (Fill Remaining Slots)
        // ======================================================
        // Recalculate target dynamically.
        // If Topic phase only found 3 items, Global will try to find (10 - 1 - 3) = 6 items.
        int currentCount = finalTopicIds.size();
        int globalTarget = (ITEMS_PER_PAGE - TARGET_QUESTIONS) - currentCount;

        fillBucket(
                userId,
                finalGlobalIds,
                uniqueIdsInResponse, // Global fetch will now skip IDs found in Phase A
                globalTarget,
                pageNumber,
                (offset, limit) -> fetchGlobalCandidates(FeedRedisKeys.TRENDING_24H, offset, limit),
                FeedDeduplicationService.ContentType.ANSWER
        );
        currentCount+=finalGlobalIds.size();
        fillBucket(
                userId,
                finalGlobalIds,
                uniqueIdsInResponse, // Global fetch will now skip IDs found in Phase A
                (ITEMS_PER_PAGE - TARGET_QUESTIONS) - currentCount,
                pageNumber,
                (offset, limit) -> fetchGlobalCandidates(FeedRedisKeys.TRENDING_7D, offset, limit),
                FeedDeduplicationService.ContentType.ANSWER
        );
        currentCount+=finalGlobalIds.size();
        fillBucket(
                userId,
                finalGlobalIds,
                uniqueIdsInResponse, // Global fetch will now skip IDs found in Phase A
                (ITEMS_PER_PAGE - TARGET_QUESTIONS) - currentCount,
                pageNumber,
                (offset, limit) -> fetchGlobalCandidates(FeedRedisKeys.TRENDING_30D, offset, limit),
                FeedDeduplicationService.ContentType.ANSWER
        );

        // ======================================================
        // PHASE C: QUESTION BUCKET (Target: 1)
        // ======================================================
        // Note: Questions have their own ID space, so we technically don't need
        // to check against Answer IDs, but good practice to keep the set separate if needed.
        fillBucket(
                userId,
                finalQuestionIds,
                null, // No exclusion needed against Answers (Questions have diff IDs)
                TARGET_QUESTIONS,
                pageNumber,
                (offset, limit) -> fetchGlobalCandidates(GLOBAL_QUESTIONS_KEY, offset, limit),
                FeedDeduplicationService.ContentType.QUESTION
        );

        // ======================================================
        // PHASE D: FALLBACK & ASSEMBLY
        // ======================================================
        if (finalTopicIds.isEmpty() && finalGlobalIds.isEmpty()) {
            return getFallbackFeedFromDb(userId, pageNumber);
        }

        List<FeedItemDto> feed = new ArrayList<>();

        // Hydrate and Add
        addToFeed(feed, finalTopicIds, "ANSWER", userId);
        addToFeed(feed, finalGlobalIds, "ANSWER", userId);
        addToFeed(feed, finalQuestionIds, "QUESTION", userId);

        Collections.shuffle(feed);
        return feed;
    }

    // ==========================================================
    // CORE LOGIC: The "Smart Fill" Loop
    // ==========================================================
    /**
     * Tries to fill a list with 'target' number of UNSEEN items.
     * If the first batch is all duplicates, it fetches the next batch automatically.
     */
    private void fillBucket(
            Long userId,
            List<Long> bucket,
            Set<Long> uniqueIdsInResponse, // <-- New Parameter
            int target,
            int userPageNumber,
            CandidateFetcher fetcher,
            FeedDeduplicationService.ContentType type
    ) {
        if (target <= 0) return;

        int internalOffset = userPageNumber * ITEMS_PER_PAGE;
        int attempts = 0;

        while (bucket.size() < target && attempts < MAX_FETCH_ATTEMPTS) {

            // 1. Fetch Batch (Fetch 2x target to optimize chances)
            int fetchSize = target * 2;
            List<Long> candidates = fetcher.fetch(internalOffset, internalOffset + fetchSize - 1);

            if (candidates.isEmpty()) break;

            // 2. Filter via Bloom Filter (History Check)
            List<Long> freshIds = deduplicationService.filterNotSeen(userId, type, candidates);

            // 3. Add to Bucket (with Exclusion Check)
            for (Long id : freshIds) {
                if (bucket.size() >= target) break;

                // ✅ DUPLICATE CHECK:
                // If we already selected this ID in a previous phase (e.g. Topic), skip it!
                if (uniqueIdsInResponse != null && uniqueIdsInResponse.contains(id)) {
                    continue;
                }

                bucket.add(id);
                if (uniqueIdsInResponse != null) {
                    uniqueIdsInResponse.add(id);
                }
            }

            internalOffset += fetchSize;
            attempts++;
        }
    }

    // Functional Interface to allow passing different fetch logic (Topic vs Global)
    @FunctionalInterface
    interface CandidateFetcher {
        List<Long> fetch(long start, long end);
    }

    private void addToFeed(List<FeedItemDto> feed, List<Long> ids, String type, Long userId) {
        if(ids.isEmpty()) return;
        if(type.equals("ANSWER")){
            List<AnswerResponseDto> dtos = answerService.getAnswersDetailsBatch(ids, userId);

            for(AnswerResponseDto dto:dtos){
                feed.add(GenericFeedItem.builder().type("ANSWER").data(dto).build());
            }


        }else if (type.equals("QUESTION")){
            List<QuestionMetaDataDto> dtos = questionService.getQuestionBatchDetails(ids, userId);
            for(QuestionMetaDataDto dto:dtos){
                feed.add(GenericFeedItem.builder().type("QUESTION").data(dto).build());
            }
        }
    }
    // ==========================================================
    // DATA FETCHERS (Redis)
    // ==========================================================

    private List<Long> fetchGlobalCandidates(String key, long start, long end) {
        Set<String> ids = redisZSetService.getTop(key, start, end);
        if (ids == null) return Collections.emptyList();

        return ids.stream().map(Long::valueOf).collect(Collectors.toList());
    }

    private List<Long> fetchTopicCandidates(Set<Long> topicIds, long start, long end) {
        List<Long> candidates = new ArrayList<>();
        int checkedTopics = 0;

        // Strategy: Round Robin or Top 5 Topics
        for (Long topicId : topicIds) {
            if (checkedTopics++ >= 5) break; // Limit Redis calls

            String key = String.format(FeedRedisKeys.TOPIC_TRENDING_KEY_TEMPLATE, topicId);
            Set<String> ids = redisZSetService.getTop(key, start, end);

            if (ids != null) {
                ids.stream().map(Long::valueOf).forEach(candidates::add);
            }
        }

        // Shuffle candidates before returning so we don't just see Topic A then Topic B
        Collections.shuffle(candidates);
        return candidates;
    }

    // ==========================================================
    // FALLBACK (Database)
    // ==========================================================
    private List<FeedItemDto> getFallbackFeedFromDb(Long userId, int pageNumber) {

        List<FeedItemDto> feed = new ArrayList<>();
        int target = TARGET_ANSWERS;

        // --- TIER 1: Personalized Trending (Best Quality) ---
        // Try to get standard personalized feed first
        List<Long> trendingIds = answerRepository.findPersonalizedFeedIds(
                userId, target * 2, pageNumber * target
        );

        List<Long> freshIds = deduplicationService.filterNotSeen(
                userId, FeedDeduplicationService.ContentType.ANSWER, trendingIds
        );

        addToFeed(feed, freshIds.stream().limit(TARGET_ANSWERS).toList(), "ANSWER", userId);

        // If we are full, stop here
        if (feed.size() >= target) return feed;

        // --- TIER 2: Recent by Topic (Freshness Strategy) ---
        // "Okay, trending is all seen. Show me what's NEW in my topics."
        int needed = target - feed.size();
        List<Long> recentTopicIds = answerRepository.findRecentIdsByTopic(userId, needed * 2);

        List<Long> freshRecentIds = deduplicationService.filterNotSeen(
                userId, FeedDeduplicationService.ContentType.ANSWER, recentTopicIds
        );

        // Avoid adding duplicates that we might have just added in Tier 1
        // (Though rare, recent stuff can be trending)
        filterDuplicatesFromFeed(feed, freshRecentIds);
        addToFeed(feed, freshRecentIds.parallelStream().limit(Math.max(TARGET_ANSWERS-feed.size(),0)).toList(), "ANSWER", userId);

        if (feed.size() >= target) return feed;

        // --- TIER 3: Global Recent (Panic Strategy) ---
        // "User has seen everything in their topics. Show global new stuff."
        needed = target - feed.size();
        List<Long> globalIds = answerRepository.findGlobalRecentIds(needed * 2);

        List<Long> freshGlobalIds = deduplicationService.filterNotSeen(
                userId, FeedDeduplicationService.ContentType.ANSWER, globalIds
        );

        filterDuplicatesFromFeed(feed, freshGlobalIds);
        addToFeed(feed, freshGlobalIds.stream().limit(Math.max(TARGET_ANSWERS - feed.size(), 0)).toList(), "ANSWER", userId);

        return feed;
    }

    // --- HELPER: Prevent adding the same ID twice in the same response ---
    private void filterDuplicatesFromFeed(List<FeedItemDto> currentFeed, List<Long> candidateIds) {
        // Extract IDs currently in the feed object to a temporary Set
        Set<Long> existingIds = currentFeed.stream()
                .map(item -> ((AnswerResponseDto) item.getData()).getId())
                .collect(Collectors.toSet());

        // Remove candidates that are already in the feed
        candidateIds.removeIf(existingIds::contains);
    }
}



































