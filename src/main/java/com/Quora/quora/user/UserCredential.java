package com.Quora.quora.user;

import com.Quora.quora.Util.CredentialDetailsConverter;
import com.Quora.quora.user.CredentialDetails;
import com.Quora.quora.user.CredentialType;
import com.Quora.quora.user.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_credentials")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CredentialType type;

    private boolean isHighlighted;

    // The Magic Column
    @Convert(converter = CredentialDetailsConverter.class)
    @Column(columnDefinition = "json", nullable = false)
    private CredentialDetails details;
}