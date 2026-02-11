package com.Quora.quora.comments;

public record CommentDeletedEvent(Long commentId, Long answerId, boolean isRoot) {}