package com.Quora.quora.answer;

import lombok.Builder;
import lombok.Data;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AnswerMetadataDto {

    // --- Interaction State (Specific to the Current User) ---

    // Helps the UI decide to paint the arrow Blue (UP), Red (DOWN), or Grey (NONE)
    private VoteStatus voteStatus;

    // Determines if "Edit" and "Delete" buttons should be visible
    private boolean isAuthor;

    // Determines if the "Follow" button should be "Following" or "Follow"
    private boolean isFollowingAuthor;
    private LocalDateTime createdAt;
    // --- Statistical Metadata ---

    // Quora heavily emphasizes view counts as social proof
    private Long viewCount;
    private Long commentCount;
    private Long upVoteCount;
    // Optional: If you want to show "Shared 5 times"
    private Long shareCount;
}

