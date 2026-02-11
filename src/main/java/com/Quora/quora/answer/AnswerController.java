package com.Quora.quora.answer;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/answers")
@RequiredArgsConstructor
public class AnswerController {

    @Autowired
    private AnswerService answerService;
    @Autowired
    private final AnswerVoteService answerVoteService;

    /**
     * Endpoint to post a new answer.
     * * @param postAnswerDto Contains userId, questionId, credentialId, and content.
     * @return The created answer with metadata.
     */
    @PostMapping
    public ResponseEntity<AnswerResponseDto> postAnswer(@RequestBody PostAnswerDto postAnswerDto) {
        // We pass postAnswerDto.getUsrId() as the second argument (currentUserId)
        // because the person posting the answer is the one viewing the response.
        AnswerResponseDto response = answerService.postAnswer(postAnswerDto, postAnswerDto.getUsrId());
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint to view a specific answer.
     * This triggers the View Count increment and fetches metadata (Upvoted/Downvoted status)
     * relative to the 'currentUserId'.
     *
     * @param answerId The ID of the answer to view.
     * @param currentUserId The ID of the user viewing the answer (needed for VoteStatus and Follow status).
     * @return The detailed answer response.
     */
    @GetMapping("/{answerId}")
    public ResponseEntity<AnswerResponseDto> getAnswerDetails(
            @PathVariable Long answerId,
            @RequestParam(name = "userId") Long currentUserId) {

        AnswerResponseDto response = answerService.getAnswerDetails(answerId, currentUserId);
        return ResponseEntity.ok(response);
    }

    // ... inside AnswerController class ...

    /**
     * Endpoint to delete an answer.
     * * @param answerId The ID of the answer to delete.
     * @param currentUserId The ID of the user trying to delete it (for ownership check).
     * @return 204 No Content if successful.
     */
    @DeleteMapping("/{answerId}")
    public ResponseEntity<Void> deleteAnswer(
            @PathVariable Long answerId,
            @RequestParam(name = "usrId") Long currentUserId) {

        answerService.deleteAnswer(answerId, currentUserId);

        // Return 204 No Content (Standard for Delete operations)
        return ResponseEntity.noContent().build();
    }

    /**
     * Endpoint to UPVOTE an answer.
     * Logic: If already upvoted, it removes the vote (toggles off).
     * If downvoted, it switches to upvote.
     * * URL: POST /api/answers/{answerId}/upvote?userId=123
     */
    @PostMapping("/{answerId}/upvote")
    public ResponseEntity<Void> upvoteAnswer(
            @PathVariable Long answerId,
            @RequestParam Long userId
    ) {
        answerVoteService.upvoteAnswer(answerId, userId);
        return ResponseEntity.ok().build();
    }

    /**
     * Endpoint to DOWNVOTE an answer.
     * Logic: If already downvoted, it removes the vote (toggles off).
     * If upvoted, it switches to downvote.
     * * URL: POST /api/answers/{answerId}/downvote?userId=123
     */
    @PostMapping("/{answerId}/downvote")
    public ResponseEntity<Void> downvoteAnswer(
            @PathVariable Long answerId,
            @RequestParam Long userId
    ) {
        answerVoteService.downvoteAnswer(answerId, userId);
        return ResponseEntity.ok().build();
    }
}