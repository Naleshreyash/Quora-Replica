package com.Quora.quora.question;



import com.Quora.quora.user.AuthorDto;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class QuestionDto {
    private Long id;
    private String title;
    private String description;
    private AuthorDto author;        // The person who asked
    private LocalDateTime createdAt;

    // Stats
    private int answerCount;
    private int followerCount; // If you have this feature

    // Tags
    private List<String> topics;
}