package com.Quora.quora.answer;

import java.util.List;

public record AnswerDeleteEvent(
        Long ansId,

        Long queId
) {}
