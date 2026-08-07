package com.sarura.activities_service.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Thrown when user-management rejects the caller's token (expired, invalid,
// or otherwise) while this service is forwarding it to resolve identity.
// Mapped to a real 401 so the client's own "session expired -> log back in"
// handling actually fires, instead of this surfacing as a generic 500 that
// leaves the client stuck with no idea their session died.
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class UpstreamAuthException extends RuntimeException {
    public UpstreamAuthException(String message) {
        super(message);
    }
}
