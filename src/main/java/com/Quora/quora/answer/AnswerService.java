package com.Quora.quora.answer;

import com.Quora.quora.question.Question;
import com.Quora.quora.question.QuestionRepository;
import com.Quora.quora.topic.Topic;
import com.Quora.quora.user.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class AnswerService {

    @Autowired private AnswerRepository answerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private  AnswerVoteRepository voteRepository;
    @Autowired private UserFollowRepository userFollowRepository;
    @Autowired private UserCredentialRepository userCredentialRepository;
    @Autowired private UserMapperService userMapperService;
    @Autowired private AnswerMapper answerMapper;


    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;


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

    private final ApplicationEventPublisher eventPublisher;

    public AnswerService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }




    @Transactional
    public AnswerResponseDto postAnswer(PostAnswerDto postAnswerDto,Long usrId){
        User user=userRepository.findById(postAnswerDto.getUsrId())
                .orElseThrow(()->new RuntimeException("User not found"));

        Question question=questionRepository.findById(postAnswerDto.getQueId())
                .orElseThrow(()->new RuntimeException("Question not found"));

        if(postAnswerDto.content==null || postAnswerDto.content.trim().isEmpty()){
            throw new RuntimeException("Answer cannot be blank");
        }
        Answer answer = Answer.builder()
                .author(user)
                .content(postAnswerDto.content)
                .credId(postAnswerDto.getUsrCreId())
                .question(question)
                .build();

        Answer savedAnswer=answerRepository.save(answer);
        AuthorDto authorDto=userMapperService.mapToAuthorDto(savedAnswer.getAuthor());
        UserCredential userAnswerCredential=null;
        if(postAnswerDto.getUsrCreId()!=null){
            userAnswerCredential= userCredentialRepository.findById(postAnswerDto.getUsrCreId()).orElseThrow(() -> new RuntimeException("credential not found"));
        }
        AnswerResponseDto response=AnswerResponseDto.builder()
              
                .queId(postAnswerDto.getQueId())
                .questionTitle(question.getTitle())
               
                .metadata(answerMapper.toAnswerMetadata(savedAnswer,usrId))
                .usrAnswerCred(userAnswerCredential!=null?userAnswerCredential.getDetails().getMainText():"")
                .id(savedAnswer.getId())
                .content(savedAnswer.getContent())
                .author(authorDto)
                .build();
        String answerKey = ANSWER_KEY_PREFIX + response.getId();
        String answerStatsKey = answerKey + STATS_KEY_SUFFIX;
        String questionStatsKey = QUESTION_KEY_PREFIX + postAnswerDto.getQueId() + STATS_KEY_SUFFIX;
        redisTemplate.opsForValue()
                .set(answerKey, response, 24, TimeUnit.HOURS);
        stringRedisTemplate.opsForHash()
                .increment(answerStatsKey, UPVOTE_COUNT, 0);

        stringRedisTemplate.opsForHash()
                .increment(answerStatsKey, DOWNVOTE_COUNT, 0);

        stringRedisTemplate.opsForHash()
                .increment(answerStatsKey, COMMENT_COUNT, 0);

        // Increment question answer count
        stringRedisTemplate.opsForHash()
                .increment(questionStatsKey, ANSWER_COUNT, 1);

        // TTL safety
        stringRedisTemplate.expire(answerStatsKey, 1, TimeUnit.DAYS);
        stringRedisTemplate.expire(questionStatsKey, 1, TimeUnit.DAYS);
        eventPublisher.publishEvent(
                new AnswerPostedEvent(savedAnswer.getId(), question.getId(),question.getTopics().stream().map(Topic::getId).toList(),response)
        );
        return response;

    }



    public List<AnswerResponseDto> getAnswersByQuestionId(
            Long queId,
            Long usrId,
            int pageNumber
    ) {
        Question question = questionRepository.findById(queId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found"));

        PageRequest topPage = PageRequest.of(pageNumber, 5);
        PageRequest recentPage = PageRequest.of(pageNumber, 5);

        Page<Answer> topAnswers = answerRepository.findTopAnswers(queId, topPage);
        Page<Answer> recentAnswers = answerRepository.findRecentAnswers(queId, recentPage);

        // 🔑 Deduplicate + preserve order
        LinkedHashMap<Long, Answer> merged = new LinkedHashMap<>();

        for (Answer a : topAnswers) {
            merged.put(a.getId(), a);
        }

        for (Answer a : recentAnswers) {
            merged.putIfAbsent(a.getId(), a);
        }
        List<AnswerResponseDto> responseList=merged.values().stream()
                .limit(10)
                .map(answer -> answerMapper.toDto(answer, usrId))
                .toList();
            eventPublisher.publishEvent(
                    new AnswerFetchedEvent(
                            responseList.stream().map(AnswerResponseDto::getId).toList(),queId
                    )
            );
        return responseList;
    }

    // ✅ NEW: The Batch Hydration Method
    public List<AnswerResponseDto> getAnswersDetailsBatch(List<Long> answerIds, Long currentUserId) {
        if (answerIds.isEmpty()) return Collections.emptyList();

        // --- QUERY 1: Fetch Entities (Answers, Authors, Questions) ---
        List<Answer> answers = answerRepository.findAllByIdIn(answerIds);

        // Optimize: Create a list of Author IDs for the next query
        List<Long> authorIds = answers.stream()
                .map(a -> a.getAuthor().getId())
                .distinct()
                .toList();

        // --- QUERY 2: Fetch Votes (Map<AnswerId, VoteStatus>) ---
        Map<Long, VoteStatus> voteMap = new HashMap<>();
        if (currentUserId != null) {
            List<Object[]> votes = voteRepository.findVotesForUserAndAnswers(currentUserId, answerIds);

            for (Object[] row : votes) {
                Long answerId = (Long) row[0];

                // ❌ OLD: Direct cast (Causes ClassCastException)
                // voteMap.put(answerId, (VoteStatus) row[1]);

                // ✅ NEW: Handle String-to-Enum conversion manually
                Object rawVote = row[1];
                VoteStatus status;

                if (rawVote instanceof VoteStatus) {
                    // If Hibernate behaves and returns the Enum
                    status = (VoteStatus) rawVote;
                } else {
                    // If Hibernate returns the raw String ("UPVOTE")
                    status = VoteStatus.valueOf((String) rawVote);
                }

                voteMap.put(answerId, status);
            }
        }

        // --- QUERY 3: Fetch Follows (Set<AuthorId>) ---
        Set<Long> followedAuthors;
        if (currentUserId != null && !authorIds.isEmpty()) {
            followedAuthors = userFollowRepository.findFollowedAuthorIds(currentUserId, authorIds);
        } else {
            followedAuthors = new HashSet<>();
        }

        // --- ASSEMBLY: Stitch it together in memory ---
        return answers.stream().map(answer -> {
            // Lookup Vote (O(1) speed)
            VoteStatus myVote = voteMap.getOrDefault(answer.getId(), null);

            // Lookup Follow (O(1) speed)
            boolean isFollowing = followedAuthors.contains(answer.getAuthor().getId());

            // Convert to DTO
            return mapToDto(answer, myVote, isFollowing, currentUserId);
        }).collect(Collectors.toList());
    }

    // Standard DTO Mapper
    private AnswerResponseDto mapToDto(Answer answer, VoteStatus voteStatus, boolean isFollowing, Long currentUserId) {
        boolean isAuthor = currentUserId != null && currentUserId.equals(answer.getAuthor().getId());

        Long viewCount = stringRedisTemplate.opsForHash().increment(ANSWER_KEY_PREFIX + answer.getId() + STATS_KEY_SUFFIX, VIEW_COUNT, 0);
        Long commentCount=stringRedisTemplate.opsForHash().increment(ANSWER_KEY_PREFIX+answer.getId()+STATS_KEY_SUFFIX,COMMENT_COUNT,0);
        Long upvoteCount=stringRedisTemplate.opsForHash().increment(ANSWER_KEY_PREFIX+answer.getId()+STATS_KEY_SUFFIX,UPVOTE_COUNT,0);
        return AnswerResponseDto.builder()
                .id(answer.getId())
                .content(answer.getContent())
                .queId(answer.getQuestion().getId())
                .questionTitle(answer.getQuestion().getTitle())
                .author(userMapperService.mapToAuthorDto(answer.getAuthor()))
                .metadata(AnswerMetadataDto.builder()
                        .voteStatus(voteStatus)         // Injected from Batch
                        .isFollowingAuthor(isFollowing) // Injected from Batch
                        .isAuthor(isAuthor)
                        .viewCount(viewCount)
                        .createdAt(answer.getCreatedAt())
                        .upVoteCount(upvoteCount)
                        .commentCount(commentCount)
                        .build())
                .build();
    }




    @Transactional
    public AnswerResponseDto getAnswerDetails(Long answerId,Long currentUserId){
// 1. Increment View Count (Atomic DB update)
        // We do this first so the fetched answer entity reflects the new count (eventually)
        // or we just rely on the entity's state + 1.
        // For the naive approach, simply calling this is enough.


        // 2. Fetch the Answer Entity
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new RuntimeException("Answer not found with id: " + answerId));





        // 5. Build and Return Response
        return answerMapper.toDto(answer,currentUserId);
    }


    // Formatter for the fallback date (e.g., "May 2023")



// ... inside AnswerService class ...
    @Transactional
    public void deleteAnswer(Long answerId, Long userId) {
        // 1. Fetch the answer
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new RuntimeException("Answer not found with id: " + answerId));

        // 2. Security Check: Ensure the user owns this answer
        // (In a real app, Admin roles would also be allowed to bypass this)
        if (!answer.getAuthor().getId().equals(userId)) {
            throw new RuntimeException("Unauthorized: You can only delete your own answers");
        }

        // 3. Delete
        // Since your Answer entity doesn't have @SQLDelete (Soft Delete) yet,
        // this will perform a hard delete (DELETE FROM answers WHERE id = ...)
        answerRepository.delete(answer);
        String answerKey = ANSWER_KEY_PREFIX + answerId;
        String answerStatsKey = answerKey + STATS_KEY_SUFFIX;

        redisTemplate.delete(answerKey);
        stringRedisTemplate.delete(answerStatsKey);



        String questionStatsKey = QUESTION_KEY_PREFIX + answer.getQuestion().getId() + STATS_KEY_SUFFIX;
        Long count=stringRedisTemplate.opsForHash().increment(questionStatsKey,ANSWER_COUNT,-1);
        if( count < 0){
            stringRedisTemplate.opsForHash()
                    .put(questionStatsKey, ANSWER_COUNT, 0);
        }
        stringRedisTemplate.expire(questionStatsKey,1,TimeUnit.DAYS);
        eventPublisher.publishEvent(
                new AnswerDeleteEvent(
                        answerId, answer.getQuestion().getId()
                )
        );

    }



}
