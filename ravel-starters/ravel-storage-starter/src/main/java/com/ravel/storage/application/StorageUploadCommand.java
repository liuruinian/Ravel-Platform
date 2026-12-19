package com.ravel.storage.application;

import java.io.InputStream;
import java.util.function.Supplier;

public record StorageUploadCommand(String fileName, String contentType, long size, String uploadedBy,
                                   Supplier<InputStream> content) { }
