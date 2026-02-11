package com.Quora.quora.comments;

import com.Quora.quora.user.AuthorDto; // Reuse your AuthorDto
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ResponseCommentDto {
    private Long id;
    private String content;
    private LocalDateTime createdAt;
    private int upvoteCount;
    private AuthorDto author; // Who wrote this?
    private int downvoteCount;
    // Metadata for UI
    private int replyCount;   // "View 5 replies"
    private Long parentId;    // To help UI thread it correctly
    private boolean isEdited;
}