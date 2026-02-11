package com.Quora.quora.user;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface UserFollowRepository extends JpaRepository<UserFollow, UserFollowKey> {

    // Check if User A follows User B (For the UI button status)
    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);

    // Get count of Followers for Profile
    long countByFollowingId(Long userId);

    // Get count of Following for Profile
    long countByFollowerId(Long userId);

    // Get list of Followers (Paged)
    Page<UserFollow> findByFollowingId(Long userId, Pageable pageable);


    @Query(value = """
            select f.following_id
            from user_follows f
            where f.follower_id = :currentUserId
            and f.following_id in :authorIds
            """,nativeQuery = true)
    Set<Long> findFollowedAuthorIds(@Param("currentUserId") Long currentUserId, @Param("authorIds")List<Long> authorIds);

}