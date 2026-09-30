package com.supermarket.common.exception;

public class BusinessValidationException extends LocalizedException {

    public BusinessValidationException(ErrorMessage errorMessage, Object... args) {
        super(errorMessage, args);
    }
}
