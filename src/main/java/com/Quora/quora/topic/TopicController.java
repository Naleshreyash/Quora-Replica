package com.Quora.quora.topic;


import org.springframework.web.bind.annotation.RestController;




import com.Quora.quora.topic.CredentialTopicDetails;
import com.Quora.quora.topic.TopicDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
@RequiredArgsConstructor
public class TopicController {

    private final TopicService topicService;

    // =================================================================
    // 1. CREATE
    // =================================================================
    @PostMapping
    public ResponseEntity<Topic> createTopic(@RequestBody TopicDto topicDto) {
        Topic createdTopic = topicService.createTopic(topicDto);
        return new ResponseEntity<>(createdTopic, HttpStatus.CREATED);
    }

    @PostMapping("/batchCreate")
    public ResponseEntity<List<Topic>> batchCreateTopic(@RequestBody List<TopicDto> topicDto) {
        List<Topic> createdTopic = topicService.batchCreateTopic(topicDto);
        return new ResponseEntity<>(createdTopic, HttpStatus.CREATED);
    }

    // =================================================================
    // 2. READ & SEARCH
    // =================================================================

    /**
     * Search topics for dropdowns (autocomplete).
     * Usage: GET /api/topics/search?query=java
     */
    @GetMapping("/search")
    public ResponseEntity<List<TopicDto>> searchTopics(@RequestParam String query) {
        return ResponseEntity.ok(topicService.searchTopic(query));
    }

    /**
     * Get full topic page details (Stats + Recent Questions).
     * Usage: GET /api/topics/5
     */
    @GetMapping("/{id}")
    public ResponseEntity<CredentialTopicDetails> getTopicDetails(@PathVariable Long id) {
        // We pass the ID string as the second arg because your service
        // uses it for the error message "Topic X not available"
        return ResponseEntity.ok(topicService.getTopicDetails(id, String.valueOf(id)));
    }

    // =================================================================
    // 3. ACTIONS (FOLLOW / UNFOLLOW)
    // =================================================================

    /**
     * Follow a single topic.
     * Usage: POST /api/topics/10/follow?userId=1
     */
    @PostMapping("/{topicId}/follow")
    public ResponseEntity<String> followTopic(
            @PathVariable Long topicId,
            @RequestParam Long userId) { // Explicitly passing userId since no SecurityContext

        topicService.followTopic(userId, topicId);
        return ResponseEntity.ok("Topic followed successfully");
    }

    /**
     * Unfollow a topic.
     * Usage: DELETE /api/topics/10/follow?userId=1
     */
    @DeleteMapping("/{topicId}/unfollow")
    public ResponseEntity<String> unfollowTopic(
            @PathVariable Long topicId,
            @RequestParam Long userId) {

        topicService.unFollowTopic(userId, topicId);
        return ResponseEntity.ok("Topic unfollowed successfully");
    }

    /**
     * Batch follow during registration.
     * Usage: POST /api/topics/batch-follow?userId=1
     * Body: [1, 2, 5, 10]
     */
    @PostMapping("/batch-follow")
    public ResponseEntity<String> batchFollow(
            @RequestParam Long userId,
            @RequestBody List<Long> topicIds) {

        topicService.batchFollowTopic(userId, topicIds);
        return ResponseEntity.ok("Topics followed successfully");
    }
}