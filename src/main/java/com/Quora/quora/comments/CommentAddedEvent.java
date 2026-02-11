package com.Quora.quora.comments;

public record CommentAddedEvent(Long commentId, Long answerId, boolean isRoot) {}