package com.supermarket.common.storage;

/** A file read back from storage. */
public record StoredFile(byte[] content, String contentType) {
}
