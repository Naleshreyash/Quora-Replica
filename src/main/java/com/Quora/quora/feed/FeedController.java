package com.Quora.quora.feed;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/feed")
@RequiredArgsConstructor
public class FeedController {

     private final FeedService feedService;
    private final FeedDeduplicationService deduplicationService;

    @GetMapping("/{userId}")
    public ResponseEntity<List<FeedItemDto>> getFeed(@PathVariable Long userId ,@RequestParam int page){
        List<FeedItemDto> feedItemDtos = feedService.getFeed(userId,page);

        return new ResponseEntity<>(feedItemDtos,HttpStatus.OK);

    }

    @PostMapping("/{userId}/seen")
    public ResponseEntity<Void> markItemsSeen(
            @PathVariable Long userId,
            @RequestBody SeenItemsRequestDto request) {

        // Handle Answers
        if (request.getAnswerIds() != null && !request.getAnswerIds().isEmpty()) {
            deduplicationService.markAsSeen(
                    userId,
                    FeedDeduplicationService.ContentType.ANSWER,
                    request.getAnswerIds()
            );
        }

        // Handle Questions
        if (request.getQuestionIds() != null && !request.getQuestionIds().isEmpty()) {
            deduplicationService.markAsSeen(
                    userId,
                    FeedDeduplicationService.ContentType.QUESTION,
                    request.getQuestionIds()
            );
        }

        return ResponseEntity.ok().build();
    }

}
