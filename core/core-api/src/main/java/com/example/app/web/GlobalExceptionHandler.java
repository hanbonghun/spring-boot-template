package com.example.app.web;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.app.user.UserNotFoundException;
import com.example.domain.shared.DomainException;

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<ErrorResponse> notFound(UserNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ErrorResponse> domain(DomainException e) {
        return build(HttpStatus.BAD_REQUEST, e);
    }

    private static ResponseEntity<ErrorResponse> build(HttpStatus status, DomainException e) {
        return ResponseEntity.status(status).body(
                new ErrorResponse(Instant.now().toString(), e.code(), e.getMessage())
        );
    }

    record ErrorResponse(String timestamp, String code, String message) {}
}
