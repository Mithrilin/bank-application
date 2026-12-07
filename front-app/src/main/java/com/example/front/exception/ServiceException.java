package com.example.front.exception;

import lombok.Getter;

@Getter
public class ServiceException extends RuntimeException {

    private final ErrorResponse errorResponse;

    public ServiceException(ErrorResponse errorResponse) {
        super(errorResponse.message());
        this.errorResponse = errorResponse;
    }
}
