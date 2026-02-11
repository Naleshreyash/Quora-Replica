package com.Quora.quora.feed;

import lombok.Data;

import java.util.List;

@Data
public class SeenItemsRequestDto {
    private List<Long> answerIds;
    private List<Long> questionIds;
}