package com.Quora.quora.user;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserFollowKey implements Serializable {

    @Column(name = "follower_id")
    private Long followerId;  // The user DOING the following

    @Column(name = "following_id")
    private Long followingId; // The user BEING followed
}