package com.Quora.quora.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserCredentialRepository extends JpaRepository<UserCredential, Long> {

    /**
     * Use Case: Fetch ALL credentials for the "Edit Credentials" modal
     * or the "View Full Profile" page.
     */
    List<UserCredential> findByUserId(Long userId);

    /**
     * Use Case: Fetch ONLY the credentials the user chose to highlight
     * in their bio box (The "Credentials & Highlights" section).
     */
    List<UserCredential> findByUserIdAndIsHighlightedTrue(Long userId);

    /**
     * Use Case: If you need to group them by type in the UI
     * (e.g., "Show me only Education history").
     */
    List<UserCredential> findByUserIdAndType(Long userId, CredentialType type);
}