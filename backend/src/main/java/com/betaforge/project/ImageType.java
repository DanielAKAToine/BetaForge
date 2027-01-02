package com.betaforge.project;

import java.util.Arrays;
import java.util.Optional;

/** Recognises an image by its first bytes; the type the browser declares is not trusted. */
final class ImageType {

    private ImageType() {
    }

    static Optional<String> of(byte[] data) {
        if (matches(data, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) return Optional.of("image/png");
        if (matches(data, 0, 0xFF, 0xD8, 0xFF)) return Optional.of("image/jpeg");
        if (matches(data, 0, 'R', 'I', 'F', 'F') && matches(data, 8, 'W', 'E', 'B', 'P')) return Optional.of("image/webp");
        return Optional.empty();
    }

    private static boolean matches(byte[] data, int offset, int... expected) {
        byte[] bytes = new byte[expected.length];
        for (int i = 0; i < expected.length; i++) {
            bytes[i] = (byte) expected[i];
        }
        return data.length >= offset + bytes.length
                && Arrays.equals(data, offset, offset + bytes.length, bytes, 0, bytes.length);
    }
}
