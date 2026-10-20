package com.supermarket.common.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/**
 * Files kept in a folder on the server ({@code supermarket.storage.root}), one file per key. This is the
 * storage until the shop moves to a storage service; only this class changes then.
 */
@Slf4j
@Service
public class LocalFileStorageService implements FileStorageService {

    private static final String UNKNOWN_TYPE = "application/octet-stream";

    private final Path root;

    public LocalFileStorageService(StorageProperties properties) {
        this.root = Path.of(properties.root()).toAbsolutePath().normalize();
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        Path file = resolve(key);
        try {
            Files.createDirectories(file.getParent());
            // written next to the target first, so a half-written file is never served
            Path partial = Files.createTempFile(file.getParent(), "upload-", ".part");
            Files.write(partial, content);
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            throw unavailable("save", key, ex);
        }
    }

    @Override
    public StoredFile get(String key) {
        try {
            return new StoredFile(Files.readAllBytes(resolve(key)), contentType(key));
        } catch (IOException ex) {
            throw unavailable("read", key, ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException ex) {
            throw unavailable("delete", key, ex);
        }
    }

    /** Keys are made by the app, but a key must still never point outside the storage folder. */
    private Path resolve(String key) {
        Path file = root.resolve(key).normalize();
        if (!file.startsWith(root) || file.equals(root)) {
            throw new IllegalArgumentException("Storage key outside the storage folder: " + key);
        }
        return file;
    }

    /** Photos are stored under their real type's extension (see {@link ImageStorage}). */
    private static String contentType(String key) {
        String extension = key.substring(key.lastIndexOf('.') + 1);
        return Arrays.stream(ImageType.values())
                .filter(type -> type.extension().equals(extension))
                .map(ImageType::contentType)
                .findFirst()
                .orElse(UNKNOWN_TYPE);
    }

    private static StorageUnavailableException unavailable(String action, String key, IOException ex) {
        log.error("File storage could not {} '{}': {}", action, key, ex.toString());
        return new StorageUnavailableException();
    }
}
