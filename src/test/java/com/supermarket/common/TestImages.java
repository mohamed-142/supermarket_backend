package com.supermarket.common;

import java.util.Arrays;

/** Image bytes for upload tests: a real format signature followed by filler, as big as a test needs. */
public final class TestImages {

    private TestImages() {
    }

    public static byte[] png(int size) {
        return withSignature(size, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
    }

    public static byte[] jpeg(int size) {
        return withSignature(size, 0xFF, 0xD8, 0xFF, 0xE0);
    }

    public static byte[] webp(int size) {
        return withSignature(size, 'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P');
    }

    private static byte[] withSignature(int size, int... signature) {
        byte[] bytes = new byte[size];
        Arrays.fill(bytes, (byte) 7);
        for (int i = 0; i < signature.length; i++) {
            bytes[i] = (byte) signature[i];
        }
        return bytes;
    }
}
