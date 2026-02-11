package com.Quora.quora.comments;



import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /**
     * Endpoint to add a new comment (Root or Reply).
     * The distinction between Root/Reply is handled inside the DTO (parentCommentId field).
     * * URL: POST /api/comments?currentUserId=123
     */
    @PostMapping
    public ResponseEntity<ResponseCommentDto> addComment(
            @RequestBody RequestCommentDto requestDto,
            @RequestParam("userId") Long currentUserId
    ) {
        // Service handles the logic for linking to parent if necessary
        ResponseCommentDto response = commentService.insertComment(requestDto, currentUserId);
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint to edit an existing comment.
     * We expect a JSON body like: { "content": "Updated text here" }
     * * URL: PUT /api/comments/{commentId}?currentUserId=123
     */
   /* @PutMapping("/{commentId}")
    public ResponseEntity<ResponseCommentDto> editComment(
            @PathVariable Long commentId,
            @RequestBody Map<String, String> requestBody,
            @RequestParam("userId") Long currentUserId
    ) {
        String newContent = requestBody.get("content");

        if (newContent == null || newContent.trim().isEmpty()) {
            throw new IllegalArgumentException("Comment content cannot be empty");
        }

        ResponseCommentDto response = commentService.editComment(commentId, newContent, currentUserId);
        return ResponseEntity.ok(response);
    }*/

    /**
     * Endpoint to delete a comment.
     * * URL: DELETE /api/comments/{commentId}?currentUserId=123
     */
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long commentId,
            @RequestParam("userId") Long currentUserId
    ) {
        commentService.deleteComment(commentId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}