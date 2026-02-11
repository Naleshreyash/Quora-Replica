package com.Quora.quora.user;

import lombok.Builder;

import java.util.List;

@Builder
public record AuthorDto(
        Long id,
        String name,
        String profileImageUrl,



        // 2. The "Hover Card" List (Rich Objects)
        // Used for the popup card to show multiple proofs of credibility.
        // Logic: Contains ONLY credentials where isHighlighted = true.
        List<CredentialViewDto> collapsedProfileCredentials,

        long followerCount,
        boolean isFollowing
) {}