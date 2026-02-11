package com.Quora.quora.question;

import lombok.Builder;
import lombok.Data;

import java.util.List;
@Data
@Builder
public class QuestionUpdateDto {
    private Long questionId;
    private String title;
    private String description;
    private List<Long> topicIds;
}
