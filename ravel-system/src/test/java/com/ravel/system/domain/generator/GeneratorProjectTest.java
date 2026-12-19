package com.ravel.system.domain.generator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeneratorProjectTest {
    @Test
    void createsProjectWithActiveStatus() {
        GeneratorProject project = GeneratorProject.create("p1", "demo", "IAM", "User domain", "PostgreSQL", "ravel_user", "com.ravel.user");
        assertEquals(GeneratorProjectStatus.ACTIVE, project.status());
        assertEquals("ravel_user", project.tableName());
    }
}
