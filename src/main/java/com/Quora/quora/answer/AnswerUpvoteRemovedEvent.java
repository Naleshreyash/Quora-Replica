package com.Quora.quora.answer;

import java.util.List;

public record AnswerUpvoteRemovedEvent(
        Long answerId,

        double voterInfluence
) {}