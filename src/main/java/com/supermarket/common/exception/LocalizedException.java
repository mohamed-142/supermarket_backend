package com.supermarket.common.exception;

import java.util.Locale;

/**
 * Base of the application's exceptions: carries an {@link ErrorMessage} and its arguments, so the
 * global handler can answer in the user's language. {@link #getMessage()} is the English text, for logs.
 */
public abstract class LocalizedException extends RuntimeException {

    private final transient ErrorMessage errorMessage;
    private final transient Object[] args;

    protected LocalizedException(ErrorMessage errorMessage, Object... args) {
        super(ErrorMessages.format(errorMessage, Locale.ENGLISH, args));
        this.errorMessage = errorMessage;
        this.args = args.clone();
    }

    /** This error's text in {@code locale}. */
    public String getMessage(Locale locale) {
        return ErrorMessages.format(errorMessage, locale, args);
    }

    public ErrorMessage getErrorMessage() {
        return errorMessage;
    }
}
