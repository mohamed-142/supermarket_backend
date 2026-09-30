package com.supermarket.common.exception;

public class DuplicateResourceException extends LocalizedException {

    public DuplicateResourceException(ErrorMessage errorMessage, Object... args) {
        super(errorMessage, args);
    }
}
