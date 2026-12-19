package com.ravel.system.domain.generator;

import java.time.Instant;

public final class GeneratorProject {
    private final String id;
    private final String tenantId;
    private final String name;
    private final String description;
    private final String databaseType;
    private final String tableName;
    private final String packageName;
    private final Instant updatedAt;
    private final GeneratorProjectStatus status;

    private GeneratorProject(String id, String tenantId, String name, String description, String databaseType,
                             String tableName, String packageName, Instant updatedAt, GeneratorProjectStatus status) {
        this.id = id; this.tenantId = tenantId; this.name = name; this.description = description;
        this.databaseType = databaseType; this.tableName = tableName; this.packageName = packageName;
        this.updatedAt = updatedAt; this.status = status;
    }

    public static GeneratorProject create(String id, String tenantId, String name, String description,
                                          String databaseType, String tableName, String packageName) {
        if (tenantId == null || tenantId.isBlank() || name == null || name.isBlank() || tableName == null || tableName.isBlank() || packageName == null || packageName.isBlank()) {
            throw new IllegalArgumentException("Generator project tenant, name, table and package are required");
        }
        return new GeneratorProject(id, tenantId, name, description, databaseType == null ? "PostgreSQL" : databaseType,
                tableName, packageName, Instant.now(), GeneratorProjectStatus.ACTIVE);
    }

    public static GeneratorProject restore(String id, String tenantId, String name, String description, String databaseType,
                                           String tableName, String packageName, Instant updatedAt, GeneratorProjectStatus status) {
        return new GeneratorProject(id, tenantId, name, description, databaseType, tableName, packageName, updatedAt, status);
    }

    public String id() { return id; } public String tenantId() { return tenantId; } public String name() { return name; }
    public String description() { return description; } public String databaseType() { return databaseType; }
    public String tableName() { return tableName; } public String packageName() { return packageName; }
    public Instant updatedAt() { return updatedAt; } public GeneratorProjectStatus status() { return status; }
}
