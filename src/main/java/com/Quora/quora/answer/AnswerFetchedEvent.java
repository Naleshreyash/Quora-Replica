package com.Quora.quora.answer;

import java.util.List;

public record AnswerFetchedEvent(
        List<Long> ansId,
        Long questionId
) {}
