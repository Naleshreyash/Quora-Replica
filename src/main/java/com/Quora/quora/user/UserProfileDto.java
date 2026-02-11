package com.Quora.quora.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileDto {

    // --- 1. Basic Identity ---
    private Long id;
    private String userName;        // e.g. "@john_doe"
    private String fullName;        // e.g. "John Doe"
    private String email;           // Null if viewing someone else's profile
    private String profileImageUrl;
    private boolean isVerified;     // Blue tick status

    // --- 2. Profile Bio ---
    private String profileCredential; // The headline: "Senior Engineer at Google"
    private String description;       // The full HTML/Markdown bio
    private String joinedDate;        // Formatted: "Joined October 2019"

    // --- 3. Social Statistics ---
    private int followerCount;        // People following this user
    private int followingCount;       // People this user follows

    // Content Stats
    private int questionsCount;
    private int answersCount;
    private int followingTopicsCount;

    // --- 4. Analytics (Highlights Box) ---
    private String totalContentViews;   // e.g. "35.3M"
    private String monthlyContentViews; // e.g. "729.7K"

    // --- 5. Lists & Highlights ---

    // The Credentials Box (Work, Education, Location, etc.)
    private List<CredentialViewDto> credentials;

    // A simplified list of topics they follow
    private List<TopicSummaryDTO> followedTopics;


    // --- Nested DTO Classes ---

    @Data
    @AllArgsConstructor
    @Builder
    public static class TopicSummaryDTO {
        private Long id;
        private String name;
        private Integer followerCount;
    }

    // Re-including the Credential View DTO for completeness
    @Data
    @AllArgsConstructor
    @Builder
    public static class CredentialViewDto {
        private Long id;
        private String type;      // EMPLOYMENT, EDUCATION, LOCATION, TOPIC
        private String iconKey;   // briefcase, school, map-pin
        private String mainText;  // "Senior Dev at Google" (Bold)
        private String subText;   // "2019-Present" (Grey)
        private boolean isHighlighted;
    }
}