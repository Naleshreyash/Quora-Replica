package com.Quora.quora.answer;

import java.util.List;
import java.util.Set;

public record AnswerPostedEvent(
        Long answerId,
        Long questionId,
        List<Long> topicIds,
        AnswerResponseDto answerResponseDto
) {}
