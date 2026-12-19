package com.docspace.exception;

import org.springframework.http.HttpStatus;

/** Base class for errors we throw on purpose; carries the HTTP status. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
