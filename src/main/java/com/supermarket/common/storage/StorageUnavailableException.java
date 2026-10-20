package com.supermarket.common.storage;

import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.LocalizedException;

/** File storage could not be reached; answered as 503 so the user tries again later. */
public class StorageUnavailableException extends LocalizedException {

    public StorageUnavailableException() {
        super(ErrorMessage.FILE_STORAGE_UNAVAILABLE);
    }
}
