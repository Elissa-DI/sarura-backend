package com.sarura.notifcation_service.entities.domain;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;

@NoArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiResponse<T>{
    private final String timeStamp= LocalDateTime.now().toString();

    private HttpStatus status;
    private T data;
    private String message;

//    Constructor
    public ApiResponse(HttpStatus status, T data, String message) {
        this.status = status;
        this.data = data;
        this.message = message;
    }

//    Mapper

    public ResponseEntity<ApiResponse<T>> toResponseEntity() {
        assert  status != null;
        return ResponseEntity.status(status).body(this);
    }

}
