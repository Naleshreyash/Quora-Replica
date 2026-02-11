package com.Quora.quora.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_follows", indexes = {
        // Index 1: Fast lookup for "Who follows User X?" (Followers List)
        @Index(name = "idx_user_follow_following", columnList = "following_id"),

        // Index 2: Fast lookup for "Who does User Y follow?" (Following List)
        @Index(name = "idx_user_follow_follower", columnList = "follower_id")
})
@Getter
@Setter
@NoArgsConstructor
public class UserFollow {

    @EmbeddedId
    private UserFollowKey id;

    // relationship 1: The Follower
    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("followerId") // Maps to 'followerId' in UserFollowKey
    @JoinColumn(name = "follower_id")
    private User follower;

    // relationship 2: The Person being Followed
    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("followingId") // Maps to 'followingId' in UserFollowKey
    @JoinColumn(name = "following_id")
    private User following;

    // METADATA: The timestamp is crucial for notifications & sorting
    @CreationTimestamp
    @Column(name = "followed_at", nullable = false, updatable = false)
    private LocalDateTime followedAt;

    // Constructor helper for easy creation
    public UserFollow(User follower, User following) {
        this.follower = follower;
        this.following = following;
        this.id = new UserFollowKey(follower.getId(), following.getId());
    }
}