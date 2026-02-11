
package com.Quora.quora.comments;

import com.Quora.quora.Util.RedisZSetService;
import com.Quora.quora.answer.Answer;
import com.Quora.quora.answer.AnswerRepository;
import com.Quora.quora.comments.CommentAddedEvent;
import com.Quora.quora.comments.CommentDeletedEvent;
import com.Quora.quora.user.User;
import com.Quora.quora.user.UserMapperService;
import com.Quora.quora.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final AnswerRepository answerRepository;
    private final UserRepository userRepository;
    private final UserMapperService userMapper;
    private final ApplicationEventPublisher eventPublisher;

    // We still need Redis Service for READS (Cache-Aside),
    // but WRITES are handled in the Listener.
    private final RedisZSetService redisZSetService;

    private static final String COMMENT_RANK_KEY = "answer:%d:comments:rank";
    private static final int CACHE_TTL_SECONDS = 60; // ✅ FIXED: Short TTL

    // ==========================================================
    // 1. GET TOP COMMENTS (ID-Only Cache Strategy)
    // ==========================================================
    // ==========================================================
    // 1. GET COMMENTS (Paginated: Head vs Tail Strategy)
    // ==========================================================
    public List<ResponseCommentDto> getComments(Long answerId, int pageNumber) {
        int pageSize = 5;

        // STRATEGY A: PAGE 0 (The "Head") -> Use Redis Cache
        if (pageNumber == 0) {
            return getCachedHeadComments(answerId, pageSize);
        }

        // STRATEGY B: PAGE 1+ (The "Tail") -> Direct DB Hit
        // We don't cache these because they change too often and are rarely viewed.
        return fetchFromDb(answerId, pageNumber, pageSize);
    }

    // --------------------------------------------------------
    // Helper: Strategy A (Redis)
    // --------------------------------------------------------
    private List<ResponseCommentDto> getCachedHeadComments(Long answerId, int pageSize) {
        String rankKey = String.format(COMMENT_RANK_KEY, answerId);

        // 1. Try Redis ZSet (0 to pageSize-1)
        Set<String> topIdStrs = redisZSetService.getTop(rankKey, 0, pageSize - 1);

        // 2. HIT: IDs found in Redis
        if (topIdStrs != null && !topIdStrs.isEmpty()) {
            List<Long> ids = topIdStrs.stream().map(Long::valueOf).toList();

            // Fetch content via Primary Key (Blazing Fast)
            List<Comment> comments = commentRepository.findAllById(ids);

            // Sort in Java because findAllById doesn't guarantee order
            return comments.stream()
                    .sorted(Comparator.comparing(Comment::getUpvoteCount).reversed())
                    .map(this::mapToResponseDto)
                    .toList();
        }

        // 3. MISS: Fetch from DB and Populate Cache
        return fetchFromDbAndCache(answerId, pageSize);
    }

    // --------------------------------------------------------
    // Helper: Strategy B (Direct DB)
    // --------------------------------------------------------
    private List<ResponseCommentDto> fetchFromDb(Long answerId, int page, int size) {
        PageRequest pageReq = PageRequest.of(page, size);

        // Standard Repo Call
        List<Comment> comments = commentRepository.findRootCommentsByAnswerId(answerId, pageReq);

        return comments.stream()
                .map(this::mapToResponseDto)
                .toList();
    }

    // --------------------------------------------------------
    // Helper: Cache Warming (Only for Page 0)
    // --------------------------------------------------------
    private List<ResponseCommentDto> fetchFromDbAndCache(Long answerId, int size) {
        // Fetch Page 0 from DB
        List<Comment> comments = commentRepository.findRootCommentsByAnswerId(
                answerId, PageRequest.of(0, size)
        );

        // Populate Redis ZSet
        String rankKey = String.format(COMMENT_RANK_KEY, answerId);
        for (Comment c : comments) {
            redisZSetService.add(rankKey, c.getId().toString(), c.getUpvoteCount());
        }
        redisZSetService.expire(rankKey, CACHE_TTL_SECONDS, TimeUnit.SECONDS);

        return comments.stream().map(this::mapToResponseDto).toList();
    }

    // ==========================================================
    // 2. INSERT COMMENT
    // ==========================================================
    @Transactional
    public ResponseCommentDto insertComment(RequestCommentDto request, Long currentUserId) {
        User author = userRepository.getReferenceById(currentUserId);
        Answer answer = answerRepository.findById(request.getAnswerId())
                .orElseThrow(() -> new RuntimeException("Answer not found"));

        Comment comment = new Comment();
        comment.setContent(request.getContent());
        comment.setAuthor(author);
        comment.setAnswer(answer);
        comment.setUpvoteCount(0);

        boolean isRoot = true;

        if (request.getParentCommentId() != null) {
            Comment parent = commentRepository.findByAnswerIdAndId(request.getAnswerId(), request.getParentCommentId())
                    .orElseThrow(() -> new RuntimeException("Parent not found"));
            comment.setParentComment(parent);
            parent.setReplyCount(parent.getReplyCount() + 1);
            commentRepository.save(parent);
            isRoot = false;
        }

        Comment savedComment = commentRepository.save(comment);

        // Optimistic DB Stat Update
        answer.setCommentsCount(answer.getCommentsCount() + 1);
        answerRepository.save(answer);

        // ✅ FIXED: Publish Event (No Redis Writes Here)
        eventPublisher.publishEvent(new CommentAddedEvent(
                savedComment.getId(),
                answer.getId(),
                isRoot
        ));

        return mapToResponseDto(savedComment);
    }

    // ==========================================================
    // 3. DELETE COMMENT
    // ==========================================================
    @Transactional
    public void deleteComment(Long commentId, Long currentUserId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Not found"));

        // ... Auth Logic (omitted for brevity) ...
        boolean isAuthor = comment.getAuthor().getId().equals(currentUserId);
        boolean isAnswerOwner = comment.getAnswer().getAuthor().getId().equals(currentUserId);

        if (!isAuthor && !isAnswerOwner) {
            throw new RuntimeException("Not authorized to delete this comment");
        }
        Long answerId = comment.getAnswer().getId();
        boolean isRoot = (comment.getParentComment() == null);

        if (!isRoot) {
            Comment parent = comment.getParentComment();
            parent.setReplyCount(Math.max(0, parent.getReplyCount() - 1));
            commentRepository.save(parent);
        }

        commentRepository.delete(comment);

        Answer answer = comment.getAnswer();
        answer.setCommentsCount(Math.max(0, answer.getCommentsCount() - 1));
        answerRepository.save(answer);

        // ✅ FIXED: Publish Event
        eventPublisher.publishEvent(new CommentDeletedEvent(
                commentId,
                answerId,
                isRoot
        ));
    }

    // Helper: Hydrate Cache (Can be called on Miss)
    private void populateCache(Long answerId, List<Comment> comments) {
        // We only populate the ZSet (IDs), not the DTOs
        String rankKey = String.format(COMMENT_RANK_KEY, answerId);
        for (Comment c : comments) {
            redisZSetService.add(rankKey, c.getId().toString(), c.getUpvoteCount());
        }
        redisZSetService.expire(rankKey, CACHE_TTL_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
    }

    private ResponseCommentDto mapToResponseDto(Comment comment) {
        return ResponseCommentDto.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .upvoteCount(comment.getUpvoteCount())
                .replyCount(comment.getReplyCount())
                .author(userMapper.mapToAuthorDto(comment.getAuthor()))
                .build();
    }

}




