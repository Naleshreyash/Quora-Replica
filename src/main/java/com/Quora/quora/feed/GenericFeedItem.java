package com.Quora.quora.feed;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenericFeedItem<T> implements FeedItemDto {

    private String type;
    private T data;

    // These getters are required by the Interface,
    // but @Data generates them automatically.
    // We just need to ensure the names match.
}