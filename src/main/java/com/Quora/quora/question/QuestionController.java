package com.Quora.quora.question;



import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    // =================================================================
    // 1. CREATE QUESTION
    // =================================================================
    /**
     * Post a new question.
     * The userId must be included inside the QuestionPostDto.
     */
    @PostMapping("/post")
    public ResponseEntity<QuestionMetaDataDto> postQuestion(@RequestBody QuestionPostDto postDto) {
        QuestionMetaDataDto createdQuestion = questionService.postQuestion(postDto);
        return new ResponseEntity<>(createdQuestion, HttpStatus.CREATED);
    }

    // =================================================================
    // 2. UPDATE QUESTION
    // =================================================================
    /**
     * Update an existing question (Title, Description, Topics).
     * The questionId must be included inside the QuestionUpdateDto.
     */
    @PutMapping
    public ResponseEntity<QuestionMetaDataDto> updateQuestion(@RequestBody QuestionUpdateDto updateDto) {
        QuestionMetaDataDto updatedQuestion = questionService.updateQuestion(updateDto);
        return ResponseEntity.ok(updatedQuestion);
    }

    // =================================================================
    // 3. DELETE QUESTION
    // =================================================================
    /**
     * Delete a question by ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteQuestion(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return ResponseEntity.ok("Question deleted successfully");
    }

    // =================================================================
    // 4. DOWNVOTE ACTION
    // =================================================================
    /**
     * Toggle the downvote status for a question.
     * Since no security is used, we pass the userId as a query parameter.
     * Usage: POST /api/questions/55/downvote?userId=10
     */
    @PostMapping("/{questionId}/downvote")
    public ResponseEntity<String> toggleDownvote(
            @PathVariable Long questionId,
            @RequestParam Long userId) {

        questionService.toggleDownvote(questionId, userId);
        return ResponseEntity.ok("Downvote toggled successfully");
    }

    // ... inside QuestionController class ...

    @PostMapping("/batch")
    public ResponseEntity<List<QuestionMetaDataDto>> postBatchQuestions(@RequestBody List<QuestionPostDto> postDtos) {
        // Delegate to service
        List<QuestionMetaDataDto> response = questionService.postBatchQuestions(postDtos);

        // Return 200 OK with the list of created questions
        return ResponseEntity.ok(response);
    }
}