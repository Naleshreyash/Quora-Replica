package com.Quora.quora.comments;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepository extends JpaRepository<Comment,Long> {


    Optional<Comment> findByAnswerIdAndId(Long answerId, Long parentId);
    // 1. Fetch Root Comments (For the initial Answer loading)
    // "Find all comments for this answer that DO NOT have a parent"
    Page<Comment> findByAnswerIdAndParentCommentIsNull(Long answerId, Pageable pageable);

    // 2. Fetch Replies (When user clicks "View Replies")
    // "Find all comments that belong to this specific parent"
    Page<Comment> findByParentCommentIdOrderByCreatedAtAsc(Long parentCommentId, Pageable pageable);

    @Query("SELECT c FROM Comment c WHERE c.answer.id = :answerId AND c.parentComment IS NULL ORDER BY c.upvoteCount DESC")
    List<Comment> findTop5RootComments(Long answerId, Pageable pageable);

    List<Comment> findRootCommentsByAnswerId(Long answerId, PageRequest of);
}
