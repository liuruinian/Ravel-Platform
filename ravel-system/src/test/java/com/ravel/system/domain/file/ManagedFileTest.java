package com.ravel.system.domain.file;

import com.ravel.storage.domain.ManagedFile;
import com.ravel.storage.domain.ManagedFileStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ManagedFileTest {
    @Test
    void uploadedFileBelongsToTenantAndCanBeSoftDeleted() {
        ManagedFile file = ManagedFile.uploaded("id-1", "demo", "contract.pdf", "demo/id-1/contract.pdf",
                "application/pdf", 128, "admin", Instant.now());

        assertEquals("demo", file.tenantId());
        assertEquals(ManagedFileStatus.ACTIVE, file.status());

        file.markDeleted();

        assertEquals(ManagedFileStatus.DELETED, file.status());
        assertThrows(IllegalStateException.class, file::markDeleted);
    }

    @Test
    void rejectsNegativeSize() {
        assertThrows(IllegalArgumentException.class, () -> ManagedFile.uploaded(
                "id-1", "demo", "contract.pdf", "demo/id-1/contract.pdf", "application/pdf", -1,
                "admin", Instant.now()));
    }
}
