package com.Quora.quora.answer;

import com.Quora.quora.user.AuthorDto;
import com.Quora.quora.user.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerResponseDto {
    private Long id;
    private String content;
    private String questionTitle;
    private Long queId;
    // The User who wrote the answer
    private AuthorDto author;
    private String usrAnswerCred;
    // The dynamic state for the person VIEWING the answer
    private AnswerMetadataDto metadata;
}