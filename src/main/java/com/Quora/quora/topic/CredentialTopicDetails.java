package com.Quora.quora.topic;

import com.Quora.quora.question.Question;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CredentialTopicDetails {
    Long id;
    String name;
    int followerCount;
    String description;
    List<Question> questions;
}
