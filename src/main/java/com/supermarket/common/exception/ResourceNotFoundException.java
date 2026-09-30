package com.supermarket.common.exception;

public class ResourceNotFoundException extends LocalizedException {

    public ResourceNotFoundException(ErrorMessage errorMessage, Object... args) {
        super(errorMessage, args);
    }
}
