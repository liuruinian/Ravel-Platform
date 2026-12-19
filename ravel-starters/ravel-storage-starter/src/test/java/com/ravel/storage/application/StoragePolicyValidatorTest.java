package com.ravel.storage.application;

import com.ravel.storage.config.StorageProperties;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StoragePolicyValidatorTest {
    private final StorageProperties properties = properties();

    @Test
    void acceptsConfiguredFile() {
        StorageUploadCommand command = new StorageUploadCommand("report.pdf", "application/pdf", 128,
                "admin", () -> new ByteArrayInputStream(new byte[]{1}));
        assertDoesNotThrow(() -> StoragePolicyValidator.validate(command, properties));
    }

    @Test
    void rejectsOversizedFile() {
        StorageUploadCommand command = new StorageUploadCommand("report.pdf", "application/pdf", 129,
                "admin", () -> new ByteArrayInputStream(new byte[]{1}));
        assertThrows(IllegalArgumentException.class, () -> StoragePolicyValidator.validate(command, properties));
    }

    @Test
    void rejectsExtensionAndContentTypeOutsideAllowLists() {
        StorageUploadCommand extension = new StorageUploadCommand("report.exe", "application/pdf", 128,
                "admin", () -> new ByteArrayInputStream(new byte[]{1}));
        StorageUploadCommand contentType = new StorageUploadCommand("report.pdf", "application/zip", 128,
                "admin", () -> new ByteArrayInputStream(new byte[]{1}));
        assertThrows(IllegalArgumentException.class, () -> StoragePolicyValidator.validate(extension, properties));
        assertThrows(IllegalArgumentException.class, () -> StoragePolicyValidator.validate(contentType, properties));
    }

    private StorageProperties properties() {
        StorageProperties value = new StorageProperties();
        value.setMaxFileSizeBytes(128);
        value.setAllowedExtensions(Set.of("pdf"));
        value.setAllowedContentTypes(Set.of("application/pdf"));
        return value;
    }
}
