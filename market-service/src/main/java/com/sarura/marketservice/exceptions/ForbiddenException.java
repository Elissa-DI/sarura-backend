package com.sarura.marketservice.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Same shape as BadRequestException, just a 403 - for actions like updating
// an order that isn't tied to the caller's own product (only the farmer who
// owns the underlying product may update its orders).
@ResponseStatus(HttpStatus.FORBIDDEN)
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
