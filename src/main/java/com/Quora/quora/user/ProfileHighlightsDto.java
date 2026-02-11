package com.Quora.quora.user;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ProfileHighlightsDto {

    // 1. Credentials List
    private List<CredentialDto> credentials;

    // 2. The Stats Block
    private String totalContentViews; // Formatted "35.3M"
    private String monthlyContentViews; // Formatted "729.7K"

    // 3. Activity Highlights
    private int activeInSpacesCount; // "Active in 29 Spaces"
    private String joinedDate;       // "Joined October 2019"

    // 4. Language Blocks
    private List<LanguageActivityDto> languages;

    @Data @Builder
    public static class CredentialDto {
        private String icon; // "graduation-cap", "briefcase", "map-pin"
        private String text; // "Studied at..."
        private String subText; // "1900-present"
    }

    @Data @Builder
    public static class LanguageActivityDto {
        private String language; // "Polish"
        private int answerCount; // 1,449
    }
}