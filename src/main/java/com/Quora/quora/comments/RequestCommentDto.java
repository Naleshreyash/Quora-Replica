package com.Quora.quora.comments;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RequestCommentDto {
    @NotBlank(message = "Content cannot be empty")
    private String content;

    @NotNull(message = "Answer ID is required")
    private Long answerId;

    // Optional: If null, it's a root comment. If set, it's a reply.
    private Long parentCommentId;
}