package com.Quora.quora.answer;

import java.util.List;

public record AnswerDownvoteRemovedEvent(
        Long answerId,

        double voterInfluence
) {}