package com.Quora.quora.answer;

import java.util.List;

public record AnswerDownvotedEvent(
        Long answerId,

        double voterInfluence
) {}
