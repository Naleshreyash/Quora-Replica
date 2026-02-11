package com.Quora.quora.question;

import lombok.Data;

import java.util.List;

@Data
public class QuestionPostDto {
    private Long usrId;
    private String title;
    private String description;
    private List<Long> topicIds;

}
