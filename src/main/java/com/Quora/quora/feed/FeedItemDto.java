package com.Quora.quora.feed;


import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

public interface FeedItemDto {
    String getType();  // "ANSWER" or "QUESTION"
    Object getData();  // The actual DTO
}
