package com.ravel.system.application.generator;

import com.ravel.system.domain.generator.GeneratorProject;
import java.time.Instant;

public record GeneratorProjectView(String id, String name, String description, String databaseType, String tableName,
                                   String packageName, Instant updatedAt, String status) {
    public static GeneratorProjectView from(GeneratorProject project) { return new GeneratorProjectView(project.id(), project.name(), project.description(), project.databaseType(), project.tableName(), project.packageName(), project.updatedAt(), project.status().name()); }
}
