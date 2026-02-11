package com.Quora.quora.question;



import com.Quora.quora.question.Question;
import com.Quora.quora.question.QuestionDto;
import com.Quora.quora.topic.Topic;
import com.Quora.quora.user.UserMapperService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QuestionMapper {

    private final UserMapperService userMapper;

    public QuestionDto toDto(Question question) {
        if (question == null) return null;

        // 1. Convert Topics Set<Topic> to List<String>
        List<String> topicNames = (question.getTopics() != null)
                ? question.getTopics().stream().map(Topic::getName).toList()
                : Collections.emptyList();

        // 2. Calculate Answer Count (Safe check)
        int answerCount = (question.getAnswers() != null) ? question.getAnswers().size() : 0;

        return QuestionDto.builder()
                .id(question.getId())
                .title(question.getTitle())
                .description(question.getDescription())
                .createdAt(question.getCreatedAt())

                // Map Author (Pass topics context as null for now, or fetch if needed)
                .author(userMapper.mapToAuthorDto(question.getAuthor()))

                .answerCount(answerCount)
                .topics(topicNames)
                .build();
    }
}