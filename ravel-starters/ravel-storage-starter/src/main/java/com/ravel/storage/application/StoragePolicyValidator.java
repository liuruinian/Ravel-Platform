package com.ravel.storage.application;

import com.ravel.storage.config.StorageProperties;

import java.util.Locale;

public final class StoragePolicyValidator {
    private StoragePolicyValidator() { }

    public static void validate(StorageUploadCommand command, StorageProperties properties) {
        if (command == null || command.content() == null) throw new IllegalArgumentException("File content is required");
        if (command.fileName() == null || command.fileName().isBlank()) throw new IllegalArgumentException("File name is required");
        if (command.size() <= 0) throw new IllegalArgumentException("File must not be empty");
        if (command.size() > properties.getMaxFileSizeBytes()) throw new IllegalArgumentException("File exceeds maximum allowed size");
        String extension = extension(command.fileName());
        if (!properties.getAllowedExtensions().stream().map(value -> value.toLowerCase(Locale.ROOT)).toList().contains(extension)) {
            throw new IllegalArgumentException("File extension is not allowed");
        }
        String contentType = command.contentType() == null ? "application/octet-stream" : command.contentType().toLowerCase(Locale.ROOT);
        if (!properties.getAllowedContentTypes().stream().map(value -> value.toLowerCase(Locale.ROOT)).toList().contains(contentType)) {
            throw new IllegalArgumentException("File content type is not allowed");
        }
    }

    private static String extension(String fileName) {
        String normalized = fileName.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        int dot = normalized.lastIndexOf('.');
        if (dot <= slash || dot == normalized.length() - 1) return "";
        return normalized.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
