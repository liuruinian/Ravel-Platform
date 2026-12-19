package com.ravel.storage.application;

import com.ravel.security.context.TenantContext;
import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.domain.ManagedFile;
import com.ravel.storage.port.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StorageFileServiceTest {
    private final StorageFileRepository files = mock(StorageFileRepository.class);
    private final StorageDeletionTaskRepository deletionTasks = mock(StorageDeletionTaskRepository.class);
    private final StorageOutboxEventPublisher events = mock(StorageOutboxEventPublisher.class);
    private final ObjectStorageClient storage = mock(ObjectStorageClient.class);
    private final VirusScanner scanner = mock(VirusScanner.class);
    private final StorageProperties properties = new StorageProperties();

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void uploadScansStoresPersistsAndWritesOutbox() {
        TenantContext.setTenantId("demo");
        when(scanner.scan(any(), any(), any(), any(Long.class))).thenReturn(VirusScanResult.passed());
        StorageFileService service = service();

        StorageFileView view = service.upload(new StorageUploadCommand("report.pdf", "application/pdf", 4,
                "admin", () -> new ByteArrayInputStream(new byte[]{1, 2, 3, 4})));

        assertEquals("demo", view.objectKey().split("/")[0]);
        verify(scanner).scan(any(), eq("report.pdf"), eq("application/pdf"), eq(4L));
        verify(storage).put(contains("demo/"), eq("application/pdf"), eq(4L), any());
        verify(files).save(any(ManagedFile.class));
        verify(events).publish(argThat(event -> event.eventType().equals("StorageFileUploaded")
                && event.tenantId().equals("demo")));
    }

    @Test
    void deleteMarksMetadataEnqueuesTaskAndWritesOutboxWithoutDeletingInline() {
        TenantContext.setTenantId("demo");
        ManagedFile file = ManagedFile.uploaded("file-1", "demo", "report.pdf", "demo/file-1/report.pdf",
                "application/pdf", 4, "admin", null);
        when(files.findActiveById("demo", "file-1")).thenReturn(Optional.of(file));
        StorageFileService service = service();

        service.delete("file-1");

        verify(files).markDeleted(file);
        verify(deletionTasks).enqueue(any(StorageDeletionTask.class));
        verify(events).publish(argThat(event -> event.eventType().equals("StorageFileDeletionRequested")));
        verifyNoInteractions(storage);
    }

    private StorageFileService service() {
        properties.setAllowedExtensions(new java.util.LinkedHashSet<>(List.of("pdf")));
        properties.setAllowedContentTypes(new java.util.LinkedHashSet<>(List.of("application/pdf")));
        properties.setDownloadUrlTtl(Duration.ofMinutes(5));
        return new StorageFileService(files, deletionTasks, events, storage, scanner, properties);
    }
}
