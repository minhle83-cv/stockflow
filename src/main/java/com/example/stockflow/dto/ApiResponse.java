package com.example.stockflow.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(int status, String message, T data, Instant timestamp) {

    public static <T> ResponseEntity<ApiResponse<T>> ok(String message, T data) {
        return respond(HttpStatus.OK, message, data);
    }

    public static <T> ResponseEntity<ApiResponse<T>> created(String message, T data) {
        return respond(HttpStatus.CREATED, message, data);
    }

    public static <T> ResponseEntity<ApiResponse<T>> respond(HttpStatus status, String message, T data) {
        return ResponseEntity.status(status).body(body(status.value(), message, data));
    }

    public static <T> ApiResponse<T> body(int status, String message, T data) {
        return new ApiResponse<>(status, message, data, Instant.now());
    }
}
