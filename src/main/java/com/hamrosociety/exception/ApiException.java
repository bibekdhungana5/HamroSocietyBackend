package com.hamrosociety.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** An error with a message that is safe to show to the user. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
