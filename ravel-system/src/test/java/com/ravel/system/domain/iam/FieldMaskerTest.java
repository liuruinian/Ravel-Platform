package com.ravel.system.domain.iam;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FieldMaskerTest {
    @Test
    void supportsAllConfiguredMaskStrategies() {
        assertEquals("***********", FieldMasker.apply(new FieldMaskPolicy("phone", FieldMaskStrategy.MASK,
                null, null, null), "13800138000"));
        assertEquals("138*****000", FieldMasker.apply(new FieldMaskPolicy("phone", FieldMaskStrategy.PARTIAL,
                3, 3, null), "13800138000"));
        assertEquals("ef6ef65be57b8091684d37ed84a352351fbdaaeab716866771a086167f36151e",
                FieldMasker.apply(new FieldMaskPolicy("phone", FieldMaskStrategy.HASH,
                        null, null, null), "ravel"));
        assertNull(FieldMasker.apply(new FieldMaskPolicy("phone", FieldMaskStrategy.HIDDEN,
                null, null, null), "13800138000"));
    }

}
