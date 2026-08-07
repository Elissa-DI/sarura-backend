package com.sarura.camera_service.domains;

import com.amazonaws.Response;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiResponse <T>{

    private final String timestamp = LocalDateTime.now().toString();

    private HttpStatus status;
    private String message;
    private T data;

    public ApiResponse(HttpStatus status, String message, T data) {
        this.status= status;
        this.message= message;
        this.data= data;
    }


    public ResponseEntity<ApiResponse<T>> toResponseEntity() {
        assert status != null;
        return ResponseEntity.status(status).body(this);
    }
}
