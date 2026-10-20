package com.supermarket.common.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uploaded files kept in a folder until the shop moves to a storage service. */
class LocalFileStorageServiceTest {

    @TempDir
    Path root;

    private LocalFileStorageService storage() {
        return new LocalFileStorageService(new StorageProperties(root.toString()));
    }

    @Test
    void aStoredFile_comesBackWithItsTypeFromTheKey() {
        LocalFileStorageService storage = storage();
        byte[] content = {1, 2, 3};

        storage.put("suppliers/abc.webp", content, "image/webp");

        StoredFile file = storage.get("suppliers/abc.webp");
        assertThat(file.content()).isEqualTo(content);
        assertThat(file.contentType()).isEqualTo("image/webp");
        assertThat(Files.exists(root.resolve("suppliers/abc.webp"))).isTrue();
    }

    @Test
    void storingUnderTheSameKey_replacesTheFile() {
        LocalFileStorageService storage = storage();
        storage.put("a/b.png", new byte[]{1}, "image/png");

        storage.put("a/b.png", new byte[]{9, 9}, "image/png");

        assertThat(storage.get("a/b.png").content()).containsExactly(9, 9);
    }

    @Test
    void aDeletedFile_isGone_andDeletingItAgainIsFine() {
        LocalFileStorageService storage = storage();
        storage.put("a/b.jpg", new byte[]{1}, "image/jpeg");

        storage.delete("a/b.jpg");
        storage.delete("a/b.jpg");

        assertThat(Files.exists(root.resolve("a/b.jpg"))).isFalse();
    }

    @Test
    void aMissingFile_isReportedAsStorageUnavailable() {
        assertThatThrownBy(() -> storage().get("a/missing.png")).isInstanceOf(StorageUnavailableException.class);
    }

    @Test
    void aKeyCannotReachOutsideTheStorageFolder() {
        assertThatThrownBy(() -> storage().put("../outside.png", new byte[]{1}, "image/png"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(Files.exists(root.resolveSibling("outside.png"))).isFalse();
    }
}
