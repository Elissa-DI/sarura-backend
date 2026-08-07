package com.sarura.activities_service.exceptions.handlers;

import com.sarura.activities_service.entities.domain.ApiResponse;
import com.sarura.activities_service.exceptions.BadRequestException;
import com.sarura.activities_service.exceptions.FieldNotFoundException;
import com.sarura.activities_service.exceptions.UpstreamAuthException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.stream.Collectors;

@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> badRequestException(BadRequestException e) {
        return new ApiResponse<>(HttpStatus.BAD_REQUEST, null, e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(UpstreamAuthException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<?> upstreamAuthException(UpstreamAuthException e) {
        return new ApiResponse<>(HttpStatus.UNAUTHORIZED, null, e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(FieldNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<?> fieldNotFoundException(FieldNotFoundException e) {
        return new ApiResponse<>(HttpStatus.NOT_FOUND, null, e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> methodArgumentNotValidException(MethodArgumentNotValidException e) {
        String errorMessage = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return new ApiResponse<>(HttpStatus.BAD_REQUEST, null, errorMessage).toResponseEntity();
    }
}
