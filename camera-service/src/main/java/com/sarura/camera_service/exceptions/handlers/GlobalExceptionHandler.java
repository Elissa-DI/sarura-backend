package com.sarura.camera_service.exceptions.handlers;

import com.sarura.camera_service.domains.ApiResponse;
import com.sarura.camera_service.exceptions.BadRequestException;
import com.sarura.camera_service.exceptions.FolderNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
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
        return new ApiResponse<>(HttpStatus.BAD_REQUEST, e.getMessage(), null).toResponseEntity();
    }

    @ExceptionHandler(FolderNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<?> folderNotFoundException(FolderNotFoundException e) {
        return new ApiResponse<>(HttpStatus.NOT_FOUND, e.getMessage(), null).toResponseEntity();
    }

    // Backstop for the DB-level unique index (uq_folder_owner_name_ci) - the app-level
    // duplicate-name check in FolderService is the primary path, this only fires on a
    // genuine race between two concurrent "create folder with the same name" requests.
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> dataIntegrityViolationException(DataIntegrityViolationException e) {
        return new ApiResponse<>(HttpStatus.BAD_REQUEST, "A folder with this name already exists", null).toResponseEntity();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> methodArgumentNotValidException(MethodArgumentNotValidException e) {
        String errorMessage = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return new ApiResponse<>(HttpStatus.BAD_REQUEST, errorMessage, null).toResponseEntity();
    }
}
