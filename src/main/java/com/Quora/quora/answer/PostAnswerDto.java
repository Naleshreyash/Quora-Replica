package com.Quora.quora.answer;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PostAnswerDto {

   Long usrId;
   Long queId;
   Long usrCreId;
   String content;


}
