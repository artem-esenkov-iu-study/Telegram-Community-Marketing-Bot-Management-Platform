package com.artem_esenkov_iu_study.exception;

import com.artem_esenkov_iu_study.dto.ApiError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;


@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .sorted()
                .findFirst()
                .orElse("Invalid input");

        return ResponseEntity.badRequest().body(new ApiError(400, message));

    }


    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> serviceError(ResponseStatusException ex) {

        int status = ex.getStatusCode().value();
        String message = ex.getReason() == null ? "Request failed" : ex.getReason();

        return ResponseEntity.status(status).headers(ex.getHeaders()).body(new ApiError(status, message));

    }


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> conflict() {

        return ResponseEntity.status(409)
                .body(new ApiError(
                    409,
                    "Data conflicts with an existing record or constraint"
                ));

    }


    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> invalidRequest() {

        return ResponseEntity.badRequest().body(new ApiError(
            400,
            "Invalid request body or parameter"
        ));

    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> other(Exception ex) {

        if (ex instanceof ErrorResponse error) {

            int status = error.getStatusCode().value();
            HttpStatus http = HttpStatus.resolve(status);
            String message = http == null ? "Request failed" : http.getReasonPhrase();

            return ResponseEntity.status(status).headers(error.getHeaders()).body(new ApiError(status, message));

        }

        log.error("Unexpected error: {}", ex.getClass().getName());

        return ResponseEntity.internalServerError().body(new ApiError(
            500,
            "Internal server error"
        ));

    }

}
