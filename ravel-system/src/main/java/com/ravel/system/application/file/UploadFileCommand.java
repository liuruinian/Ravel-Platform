package com.ravel.system.application.file;

import java.io.InputStream;
import java.util.function.Supplier;

public record UploadFileCommand(String fileName, String contentType, long size, String uploadedBy,
                                Supplier<InputStream> content) {
}
