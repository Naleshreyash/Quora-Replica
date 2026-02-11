package com.Quora.quora.user;

import com.Quora.quora.Util.CredentialMapper;
import com.Quora.quora.topic.Topic;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class UserMapperService {


    public  UserProfileDto mapUserToProfileDto(User user) {
        List<UserProfileDto.TopicSummaryDTO> topicSummaryDTOS =
                (user.getFollowedTopics() != null) ?
                        topicSummaryDTOS = user.getFollowedTopics().stream()
                                .map(topic -> {
                                    return UserProfileDto.TopicSummaryDTO.builder()
                                            .id(topic.getId())
                                            .name(topic.getName())
                                            .followerCount(topic.getFollowerCount())
                                            .build();
                                }).toList()
                        : new ArrayList<>();

        return UserProfileDto.builder()
                .id(user.getId())
                .userName(user.getUserName())
                .followedTopics(topicSummaryDTOS)
                .email(user.getEmail())
                .answersCount(user.getAnswers() != null ? user.getAnswers().size() : 0)
                .questionsCount(user.getQuestions() != null ? user.getQuestions().size() : 0)
                .followingTopicsCount(user.getFollowedTopics() != null ? user.getFollowedTopics().size() : 0)
                .build();
    }

    private static final Set<CredentialType> BIO_TYPES = Set.of(
            CredentialType.EMPLOYMENT,
            CredentialType.EDUCATION,
            CredentialType.LOCATION
    );
    public  AuthorDto mapToAuthorDto(User author) {

        List<UserCredential> allCreds = author.getCredentials();


        List<CredentialViewDto> collapsedProfileCredentials = allCreds.stream()
                .filter(c -> BIO_TYPES.contains(c.getType()))
                .map(CredentialMapper::mapToDto)
                .toList();


        return AuthorDto.builder()
                .id(author.getId())
                .name(author.getUserName())
                .profileImageUrl(author.getProfileImageUrl())
                .followerCount(author.getFollowerCount())
                .collapsedProfileCredentials(collapsedProfileCredentials) // For the Hover Card
                .build();
    }
}
