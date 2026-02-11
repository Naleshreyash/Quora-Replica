package com.Quora.quora.answer;

import java.util.List;

public record AnswerUpvotedEvent(
        Long answerId,

        double voterInfluence
) {}
