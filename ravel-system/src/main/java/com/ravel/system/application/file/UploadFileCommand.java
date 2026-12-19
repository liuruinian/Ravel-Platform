package com.ravel.system.application.file;

import java.io.InputStream;

public record UploadFileCommand(String fileName, String contentType, long size, String uploadedBy,
                                InputStream content) {
}
