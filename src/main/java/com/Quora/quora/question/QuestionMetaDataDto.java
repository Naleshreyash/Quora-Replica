package com.Quora.quora.question;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class QuestionMetaDataDto {
    Long queId;
    String title;
    String description;
    Long answerCount;

}
