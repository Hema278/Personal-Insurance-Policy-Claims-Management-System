package com.insurance.document.storage;

public record StoredFileInfo(
        String storedFileName,
        String contentType,
        long fileSize,
        String checksumSha256) {
}
