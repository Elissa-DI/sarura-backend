package com.sarura.user_management.exceptions.handlers;


import com.sarura.user_management.entities.domain.ApiResponse;
import com.sarura.user_management.exceptions.BadRequestException;
import com.sarura.user_management.exceptions.EmailNotVerifiedException;
import com.sarura.user_management.exceptions.InvalidRefreshTokenException;
import com.sarura.user_management.exceptions.UserExistsException;
import com.sarura.user_management.exceptions.UserNotFoundException;
import org.apache.http.protocol.HTTP;
import org.springframework.context.MessageSource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Locale;
import java.util.stream.Collectors;

@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@EnableWebMvc
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<?> userNotFoundException(UserNotFoundException e, Locale locale){
        String errorMessage= messageSource.getMessage(e.getMessage(),e.getArgs(),locale);
        return new ApiResponse<>(HttpStatus.NOT_FOUND,null,errorMessage).toResponseEntity();
    }

    @ExceptionHandler(EmailNotVerifiedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ResponseEntity<?> emailNotVerifiedException(EmailNotVerifiedException e){
        return new ApiResponse<>(HttpStatus.FORBIDDEN,null,e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> badRequestException(BadRequestException e){
        return new ApiResponse<>(HttpStatus.BAD_REQUEST,null,e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(UserExistsException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> userExistsException(UserExistsException e){
        return new ApiResponse<>(HttpStatus.BAD_REQUEST,null,e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<?> invalidRefreshTokenException(InvalidRefreshTokenException e){
        return new ApiResponse<>(HttpStatus.UNAUTHORIZED,null,e.getMessage()).toResponseEntity();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<?> methodArgumentNotValidException(MethodArgumentNotValidException e){
        String errorMessage = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return new ApiResponse<>(HttpStatus.BAD_REQUEST,null,errorMessage).toResponseEntity();
    }

}
