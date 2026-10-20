package com.supermarket.common.storage;

import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ErrorMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Photos people upload: only JPEG, PNG or WebP up to 2 MB, judged by content, stored under random names
 * (the uploaded file name is never used as a key).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageStorage {

    public static final int MAX_MEGABYTES = 2;
    private static final long BYTES_PER_MEGABYTE = 1024L * 1024L;
    private static final long MAX_BYTES = MAX_MEGABYTES * BYTES_PER_MEGABYTE;

    private final FileStorageService storage;

    /** Reads an upload and checks it is a photo the app keeps, before anything is saved. */
    public CheckedImage check(MultipartFile file) {
        String name = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? file.getName() : file.getOriginalFilename();
        if (file.getSize() > MAX_BYTES) {
            BigDecimal megabytes = BigDecimal.valueOf(file.getSize())
                    .divide(BigDecimal.valueOf(BYTES_PER_MEGABYTE), 1, RoundingMode.UP);
            throw new BusinessValidationException(ErrorMessage.FILE_TOO_LARGE, name, megabytes, MAX_MEGABYTES);
        }
        byte[] content = bytes(file);
        ImageType type = ImageType.of(content)
                .orElseThrow(() -> new BusinessValidationException(ErrorMessage.FILE_NOT_AN_IMAGE, name));
        return new CheckedImage(name, content, type);
    }

    /** Stores a checked photo under a new random key in {@code folder} and returns that key. */
    public String store(String folder, CheckedImage image) {
        String key = folder + "/" + UUID.randomUUID() + "." + image.type().extension();
        storage.put(key, image.content(), image.type().contentType());
        return key;
    }

    public StoredFile get(String key) {
        return storage.get(key);
    }

    /** A photo no longer used; if storage is down it is only left behind, which harms no one. */
    public void deleteQuietly(String key) {
        try {
            storage.delete(key);
        } catch (StorageUnavailableException ex) {
            log.warn("Unused photo '{}' was left in storage: {}", key, ex.getMessage());
        }
    }

    private static byte[] bytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** An upload that passed {@link #check}: its name (for messages), content and real type. */
    public record CheckedImage(String name, byte[] content, ImageType type) {
    }
}
