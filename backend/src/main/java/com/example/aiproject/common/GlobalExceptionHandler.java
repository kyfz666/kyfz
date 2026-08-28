package com.example.aiproject.common;

import com.example.aiproject.preview.PreviewPortInUseException;
import com.example.aiproject.project.ValidationException;
import com.example.aiproject.task.TaskStateTransitionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({ValidationException.class, IllegalArgumentException.class, TaskStateTransitionException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.failure("VALIDATION_ERROR", exception.getMessage()));
    }

    @ExceptionHandler(PreviewPortInUseException.class)
    public ResponseEntity<ApiResponse<Void>> handlePortConflict(PreviewPortInUseException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.failure("PREVIEW_PORT_IN_USE", exception.getMessage()));
    }
}
