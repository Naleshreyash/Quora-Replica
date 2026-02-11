package com.Quora.quora.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

public interface UserRepository extends JpaRepository<User,Long> {
    boolean existsByEmail(String email);

    User findByEmail(String email);

    @Query("SELECT t.id FROM User u JOIN u.followedTopics t WHERE u.id = :userId")
    Set<Long> findFollowedTopicIds(@Param("userId") Long userId);
}
