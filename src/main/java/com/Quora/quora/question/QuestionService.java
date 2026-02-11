package com.Quora.quora.question;

import com.Quora.quora.topic.Topic;
import com.Quora.quora.topic.TopicRepository;
import com.Quora.quora.user.User;
import com.Quora.quora.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class QuestionService {

    @Autowired private UserRepository userRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private TopicRepository topicRepository;
    @Autowired private QuestionMapperService questionMapperService;
    @Autowired private RedisTemplate<String , Object> redisTemplate;
    @Autowired private final QuestionDownvoteRepository voteRepo;
    @Autowired private final StringRedisTemplate stringRedisTemplate;
    private static final String QUE_KEY_PREFIX = "question:";
    private static final String STATS_KEY_SUFFIX = ":stats";
    private static final String ANSWER_COUNT = "answerCount";
    private static final String DOWNVOTE_COUNT="downVoteCount";


    @Transactional
    public QuestionMetaDataDto postQuestion(QuestionPostDto postDto){
        validateQuestion(postDto.getTitle(),postDto.getTopicIds());

        User user=userRepository.findById(postDto.getUsrId())
                .orElseThrow(()-> new RuntimeException("User Not found, cannot post question"));

        List<Topic> topicsList = topicRepository.findAllById(postDto.getTopicIds());
        if (topicsList.isEmpty()) {
            throw new RuntimeException("Invalid Topic IDs provided. No matching topics found.");
        }

        Question question=Question.builder()
                .author(user)
                .title(postDto.getTitle().trim())
                .description(postDto.getDescription() != null ? postDto.getDescription()     : "")
                .topics(new HashSet<>(topicsList))
                .build();
        Question savedQuestion=questionRepository.save(question);
        String contentKey=QUE_KEY_PREFIX+savedQuestion.getId();
        String statsKey=contentKey+STATS_KEY_SUFFIX;


        QuestionMetaDataDto questionMetaDataDto= QuestionMapperService.mapQuestionToQuestionMetaDataDto(savedQuestion);
        redisTemplate.opsForValue().set(contentKey,questionMetaDataDto,1,TimeUnit.HOURS);
        stringRedisTemplate.opsForHash().put(statsKey, ANSWER_COUNT,0);
        stringRedisTemplate.expire(statsKey,1,TimeUnit.DAYS);
        return questionMetaDataDto;

    }
    @Transactional // Ensures Atomicity: All questions are saved, or none are.
    public List<QuestionMetaDataDto> postBatchQuestions(List<QuestionPostDto> postDtos) {
        if (postDtos == null || postDtos.isEmpty()) {
            throw new RuntimeException("Question list cannot be empty");
        }

        // 1. Convert DTOs to Entities
        List<Question> questionsToSave = new ArrayList<>();

        for (QuestionPostDto dto : postDtos) {
            // Reuse your existing validation logic
            validateQuestion(dto.getTitle(), dto.getTopicIds());

            // Fetch User (Note: In a high-perf scenario, we would cache this to avoid N user lookups)
            User user = userRepository.findById(dto.getUsrId())
                    .orElseThrow(() -> new RuntimeException("User not found for ID: " + dto.getUsrId()));

            // Fetch Topics
            List<Topic> topicsList = topicRepository.findAllById(dto.getTopicIds());
            if (topicsList.isEmpty()) {
                throw new RuntimeException("Invalid Topic IDs provided for question: " + dto.getTitle());
            }

            // Build Entity
            Question question = Question.builder()
                    .author(user)
                    .title(dto.getTitle().trim())
                    // Handle null description safely
                    .description(dto.getDescription() != null ? dto.getDescription() : "")
                    .topics(new HashSet<>(topicsList))
                    .build();

            questionsToSave.add(question);
        }

        // 2. Batch Save (Much faster than saving one by one)
        List<Question> savedQuestions = questionRepository.saveAll(questionsToSave);

        // 3. Convert back to DTOs
        return savedQuestions.stream()
                .map(q -> questionMapperService.mapQuestionToQuestionMetaDataDto(q))
                .toList();
    }
    public void validateQuestion(String title, List<Long> topicIds){
        if (title == null || title.trim().isEmpty()) {
            throw new RuntimeException("Question Title cannot be empty");
        }
        if (topicIds == null || topicIds.isEmpty()) {
            throw new RuntimeException("A question must be linked to at least one topic");
        }

    }

    @Transactional
    public QuestionMetaDataDto updateQuestion(QuestionUpdateDto updateDto){
        validateQuestion(updateDto.getTitle(),updateDto.getTopicIds());
        Question question = questionRepository.findById(updateDto.getQuestionId())
                .orElseThrow(() -> new RuntimeException("Question not found"));
        question.setTitle(updateDto.getTitle().trim());

        if (updateDto.getDescription() != null) {
            question.setDescription(updateDto.getDescription());
        }

       // 4. Update Topics (The efficient way)
        // We check if the list is present to avoid clearing topics accidentally
        if (updateDto.getTopicIds() != null && !updateDto.getTopicIds().isEmpty()) {
            List<Topic> newTopics = topicRepository.findAllById(updateDto.getTopicIds());

            if (newTopics.isEmpty()) {
                throw new RuntimeException("Invalid Topic IDs provided");
            }

            // Hibernate magic: replacing the Set triggers the necessary
            // DELETE/INSERT on the join table automatically.
            question.setTopics(new HashSet<>(newTopics));
        }


        Question updatedQuestion = questionRepository.save(question);
        QuestionMetaDataDto questionMetaDataDto=questionMapperService.mapQuestionToQuestionMetaDataDto(updatedQuestion);
        String contentKey = QUE_KEY_PREFIX + updateDto.getQuestionId();


        redisTemplate.opsForValue()
                .set(contentKey, questionMetaDataDto, 1, TimeUnit.HOURS);
        return questionMetaDataDto;
    }

    @Transactional
    public void deleteQuestion(Long questionId) {
        // 1. Check if it exists (and fetch it if you need to check ownership)
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new RuntimeException("Question not found with id: " + questionId));

        // 2. Perform the delete
        // This triggers the removal of rows in the 'question_topics' join table automatically
        questionRepository.delete(question);
        String contentKey = QUE_KEY_PREFIX + questionId;
        String statsKey   = contentKey + STATS_KEY_SUFFIX;

        redisTemplate.delete(contentKey);
        stringRedisTemplate.delete(statsKey);
    }

    @Transactional
    public void toggleDownvote(Long questionId, Long userId) {
        var key = new QuestionDownvoteKey(questionId, userId);

        String statsKey=QUE_KEY_PREFIX+questionId+STATS_KEY_SUFFIX;

        boolean questionExists = questionRepository.existsById(questionId);
        if(!questionExists){
            throw new IllegalArgumentException("Wrong question id for downvoting a question");
        }


        if (voteRepo.existsById(key)) {
            // Case A: REMOVE Downvote (Undo)
            voteRepo.deleteById(key);


            stringRedisTemplate.opsForHash().increment(statsKey,DOWNVOTE_COUNT,-1);
        } else {
            // Case B: ADD Downvote
            User user = userRepository.getReferenceById(userId); // Use proxy to save DB call
            Question question = questionRepository.getReferenceById(questionId);
            QuestionDownvote vote = new QuestionDownvote(question, user);

            voteRepo.save(vote);

            // Increment count

            stringRedisTemplate.opsForHash().increment(statsKey,DOWNVOTE_COUNT,1);
        }

        stringRedisTemplate.expire(statsKey, 24, TimeUnit.HOURS);

    }


    public QuestionMetaDataDto getQuestionDetails(Long questionId,Long userId) {
        String contentKey = QUE_KEY_PREFIX + questionId;
        String statsKey = contentKey + STATS_KEY_SUFFIX;

        // 1. Try fetching the Static Content from Redis
        QuestionMetaDataDto cachedQuestion = (QuestionMetaDataDto) redisTemplate.opsForValue().get(contentKey);

        if (cachedQuestion == null) {
            // CACHE MISS: Hit Database
            Question question = questionRepository.findById(questionId)
                    .orElseThrow(() -> new RuntimeException("Question not found"));

            // Convert to DTO (Your mapper logic here)
            cachedQuestion = questionMapperService.mapQuestionToQuestionMetaDataDto(question);

            // Save to Redis (TTL: 1 Hour)
            redisTemplate.opsForValue().set(contentKey, cachedQuestion, 1, TimeUnit.HOURS);
            //Set answer count in cache
            stringRedisTemplate.opsForHash().putIfAbsent(statsKey, ANSWER_COUNT,question.getAnswerCount());
            stringRedisTemplate.expire(statsKey,1,TimeUnit.HOURS);
            return cachedQuestion;
        }


        Long cachedAnswerCount = stringRedisTemplate.opsForHash().increment(statsKey, ANSWER_COUNT,0);

        cachedQuestion.setAnswerCount(cachedAnswerCount);

        return cachedQuestion;
    }


    public List<QuestionMetaDataDto> getQuestionBatchDetails(List<Long> questionIds, Long userId) {
        if (questionIds == null || questionIds.isEmpty()) {
            return Collections.emptyList();
        }

        // --- STEP 1: Batch Fetch from Redis (1 Network Call) ---
        List<String> keys = questionIds.stream()
                .map(id -> QUE_KEY_PREFIX + id ) // e.g., "question:101:stats"
                .toList();

        // multiGet returns a list of objects in the EXACT order of the keys
        List<Object> cachedRaw = redisTemplate.opsForValue().multiGet(keys);

        // Maps to preserve order: ID -> DTO
        Map<Long, QuestionMetaDataDto> resultMap = new HashMap<>();
        List<Long> missingIds = new ArrayList<>();

        // Process Cache Results
        for (int i = 0; i < questionIds.size(); i++) {
            Long qId = questionIds.get(i);
            Object rawVal = cachedRaw.get(i);

            if (rawVal != null) {
                QuestionMetaDataDto dto = (QuestionMetaDataDto) rawVal;

                // OPTIONAL: Fetch live real-time answer count if stored separately

                 Long liveCount = (Long) stringRedisTemplate.opsForHash().get(QUE_KEY_PREFIX+qId+STATS_KEY_SUFFIX,ANSWER_COUNT);
                 if (liveCount != null) dto.setAnswerCount(liveCount);

                resultMap.put(qId, dto);
            } else {
                missingIds.add(qId);
            }
        }

        // --- STEP 2: Fetch Missing from DB (1 DB Call) ---
        if (!missingIds.isEmpty()) {
            List<Question> dbQuestions = questionRepository.findAllById(missingIds);

            // Convert to DTOs and Add to Map
            Map<String, Object> updatesForRedis = new HashMap<>();

            for (Question q : dbQuestions) {
                QuestionMetaDataDto dto = QuestionMapperService.mapQuestionToQuestionMetaDataDto(q);
                resultMap.put(q.getId(), dto);

                // Prepare for Bulk Write-Back
                updatesForRedis.put(QUE_KEY_PREFIX + q.getId() , dto);
            }

            // --- STEP 3: Read-Repair (Write Back to Redis Asynchronously) ---
            if (!updatesForRedis.isEmpty()) {
                redisTemplate.executePipelined((RedisCallback<Object>) connection->{
                    for(Map.Entry<String,Object> entry:updatesForRedis.entrySet()){
                        redisTemplate.opsForValue().set(
                                entry.getKey(),
                                entry.getValue(),
                                24,
                                TimeUnit.HOURS
                        );
                    }
                    return null;
                });
            }
        }

        // --- STEP 4: Reassemble in Original Order ---
        // Critical: The UI expects the order it asked for (e.g. Ranking)
        return questionIds.stream()
                .map(resultMap::get)
                .filter(Objects::nonNull) // Handle invalid IDs gracefully
                .toList();
    }

}
