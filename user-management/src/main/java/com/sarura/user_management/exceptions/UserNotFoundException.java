package com.sarura.user_management.exceptions;


import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.Date;

@ResponseStatus(HttpStatus.NOT_FOUND)
@AllArgsConstructor
@Getter
public class UserNotFoundException extends RuntimeException{

    private final Date timestamp;
    private String  message ="exceptions.notFound";

    Object[] args;
    public UserNotFoundException( Object ... args) {
        this.args= args;
        this.timestamp= new Date();
    }
}
