package com.Quora.quora.answer;

import com.Quora.quora.user.UserFollowRepository;
import com.Quora.quora.user.UserMapperService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AnswerMapper {
    @Autowired
    private final UserMapperService userMapper;
    @Autowired
    private final AnswerVoteRepository voteRepository;
    @Autowired private final UserFollowRepository userFollowRepository;

    public AnswerResponseDto toDto(Answer answer,Long currentUsrId) {
        if (answer == null) return null;

        // 1. Get Question Context (Answers always have a question)
        String qTitle = (answer.getQuestion() != null) ? answer.getQuestion().getTitle() : "";
        Long qId = (answer.getQuestion() != null) ? answer.getQuestion().getId() : null;

        return AnswerResponseDto.builder()
                .id(answer.getId())
                .content(answer.getContent())
                .metadata(
                        toAnswerMetadata(answer,currentUsrId)
                )
                // Context
                .queId(qId)
                .questionTitle(qTitle)
                // Author Mapping (Pass the Question's topics as context for the bio!)
                .author(userMapper.mapToAuthorDto(
                        answer.getAuthor()

                ))
                .build();
    }

    public AnswerMetadataDto toAnswerMetadata(Answer answer, Long currentViewerId) {

        // 1. Calculate Vote Status
        VoteStatus status=null ;
        Optional<AnswerVote> existingVote = voteRepository.findByAnswerIdAndUserId(answer.getId(), currentViewerId);
        if (existingVote.isPresent()) {
            status = existingVote.get().getAnswerVote().equals(VoteStatus.UPVOTE)? VoteStatus.UPVOTE
                    :  VoteStatus.DOWNVOTE;
        }

        boolean isFollowing = userFollowRepository.existsByFollowerIdAndFollowingId(
                currentViewerId,
                answer.getAuthor().getId()
        );

        // 2. Build DTO
        return AnswerMetadataDto.builder()
                .voteStatus(status)
                .isAuthor(answer.getAuthor().getId().equals(currentViewerId)) // Check ownership
                .isFollowingAuthor(isFollowing)
                .viewCount(answer.getViewCount())
                .createdAt(answer.getCreatedAt())
                .upVoteCount(answer.getUpvoteCount())
                .commentCount(answer.getCommentsCount())
                .build();
    }
}