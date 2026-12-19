package com.ravel.system.domain.file;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FileAssetTest {
    @Test
    void uploadedFileBelongsToTenantAndCanBeSoftDeleted() {
        FileAsset asset = FileAsset.uploaded("id-1", "demo", "contract.pdf", "demo/id-1/contract.pdf",
                "application/pdf", 128, "admin", Instant.now());

        assertEquals("demo", asset.tenantId());
        assertEquals(FileAssetStatus.ACTIVE, asset.status());

        asset.delete();

        assertEquals(FileAssetStatus.DELETED, asset.status());
        assertThrows(IllegalStateException.class, asset::delete);
    }

    @Test
    void rejectsNegativeSize() {
        assertThrows(IllegalArgumentException.class, () -> FileAsset.uploaded(
                "id-1", "demo", "contract.pdf", "demo/id-1/contract.pdf", "application/pdf", -1,
                "admin", Instant.now()));
    }
}
