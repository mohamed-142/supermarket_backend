package com.supermarket.common.storage;

/**
 * Where uploaded files (supplier and invoice photos) are kept, by key. Files never leave through storage
 * directly: the API reads them here and serves them to signed-in users.
 * <p>
 * Every method throws {@link StorageUnavailableException} when storage cannot be reached, so the user is told
 * to try again later rather than seeing a server error.
 */
public interface FileStorageService {

    void put(String key, byte[] content, String contentType);

    /** The file stored under {@code key}. */
    StoredFile get(String key);

    /** Removes the file; a key that is already gone is not an error. */
    void delete(String key);
}
