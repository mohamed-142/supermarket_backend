package com.supermarket.common.exception;

public class UnauthorizedOperationException extends LocalizedException {

    public UnauthorizedOperationException(ErrorMessage errorMessage, Object... args) {
        super(errorMessage, args);
    }
}
