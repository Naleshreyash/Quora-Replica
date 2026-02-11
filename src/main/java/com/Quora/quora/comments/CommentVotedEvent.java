package com.Quora.quora.comments;

public record CommentVotedEvent(Long commentId, Long answerId, double influenceDelta) {}