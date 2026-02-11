package com.Quora.quora.user;

import com.Quora.quora.answer.Answer;
import com.Quora.quora.question.Question;
import com.Quora.quora.topic.Topic;
import com.Quora.quora.user.UserCredential;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "users", indexes = {
        // Index for login speed
        @Index(name = "idx_user_email", columnList = "email"),
        // Index for profile lookup (e.g. quora.com/profile/john-doe)
        @Index(name = "idx_user_username", columnList = "userName")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // --- Authentication ---
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    @JsonIgnore // Security: Never accidentally serialize password to JSON
    private String password;

    // --- Identity & Profile (The "Quora" Look) ---

    @Column(nullable = false, unique = true, length = 50)
    private String userName; // Unique handle (e.g. @john_doe)

    @Column(length = 100)
    private String fullName; // Display name (e.g. "John Doe")

    @Column(length = 150)
    private String profileCredential; // The tagline: "Senior Engineer at Google" or "Ph.D. in Physics"

    @Column(columnDefinition = "TEXT")
    private String description; // Full bio/about section
    @Column(length = 100)
    private String Headline;

    private String profileImageUrl; // URL to S3/Cloudinary image

    // --- Social Status & Verification ---

    @Builder.Default
    private boolean isVerified = false; // The "Blue Tick" for notable figures

    @Builder.Default
    private boolean isActive = true; // For soft banning users

    // --- Performance Metrics (Denormalization) ---
    // We store these here so we don't run COUNT(*) queries every time we show a profile card.
    // These must be updated via Events or Services.

    @Builder.Default
    private int followerCount = 0; // People following this user

    @Builder.Default
    private int followingCount = 0; // People this user follows

    @Builder.Default
    private long totalViews = 0; // "35.3M content views" (Aggregated via async jobs)
    @Builder.Default
    private double influence=0.0;
    // --- Audit ---

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // --- Relationships ---

    // 1. Content Created
    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude // Prevent Infinite Recursion/StackOverflow
    @Builder.Default
    private List<Question> questions = new ArrayList<>();

    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude
    @Builder.Default
    private List<Answer> answers = new ArrayList<>();

    // 2. Profile Details (Education, Employment, Location)
    // We need this OneToMany to easily fetch credentials for the "Highlights" box
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @Builder.Default
    private List<UserCredential> credentials = new ArrayList<>();
    // THE FIX: Direct link to the default credential
    // This creates a column 'default_credential_id' in the users table
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_credential_id")
    private UserCredential defaultCredential;
    // 3. Topics Followed
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_followed_topics",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_id")
    )
    @ToString.Exclude
    @Builder.Default
    private Set<Topic> followedTopics = new HashSet<>();

    // NOTE: We do NOT map "followers" or "following" lists here (OneToMany to UserFollow).
    // Why? If a user has 1 million followers, loading this User entity would crash the server.
    // We access followers ONLY via the UserFollowRepository.
}