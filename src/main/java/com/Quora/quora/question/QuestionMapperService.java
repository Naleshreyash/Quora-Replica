package com.Quora.quora.question;

import org.springframework.stereotype.Service;

@Service
public class QuestionMapperService {

    public static   QuestionMetaDataDto mapQuestionToQuestionMetaDataDto(Question question){
        return QuestionMetaDataDto.builder()
                .queId(question.getId())
                .title(question.getTitle())
                .answerCount(question.getAnswerCount())
                .description(question.getDescription())
                .build();
    }
}
