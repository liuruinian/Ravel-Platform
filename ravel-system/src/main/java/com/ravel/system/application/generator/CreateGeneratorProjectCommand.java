package com.ravel.system.application.generator;

public record CreateGeneratorProjectCommand(String name, String description, String databaseType,
                                            String tableName, String packageName) { }
