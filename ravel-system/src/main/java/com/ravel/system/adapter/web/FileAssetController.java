package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.storage.application.StorageDownloadUrlView;
import com.ravel.system.application.file.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@RestController
@RequestMapping("/api/files/assets")
@PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN')")
public class FileAssetController {
    private final FileAssetApplicationService files;
    public FileAssetController(FileAssetApplicationService files) { this.files = files; }

    @GetMapping
    public ApiResponse<List<FileAssetView>> list(HttpServletRequest request) {
        return ApiResponse.ok(files.list(new ListFileAssetsQuery(null)), traceId(request));
    }

    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<FileAssetView> upload(@RequestPart("file") MultipartFile file, HttpServletRequest request) throws Exception {
        if (file.isEmpty()) throw new IllegalArgumentException("File cannot be empty");
        return ApiResponse.ok(files.upload(new UploadFileCommand(file.getOriginalFilename(), file.getContentType(), file.getSize(),
                request.getUserPrincipal() == null ? null : request.getUserPrincipal().getName(), () -> {
                    try {
                        return file.getInputStream();
                    } catch (IOException exception) {
                        throw new UncheckedIOException(exception);
                    }
                })), traceId(request));
    }

    @GetMapping("/{id}/download-url")
    public ApiResponse<StorageDownloadUrlView> downloadUrl(@PathVariable String id, HttpServletRequest request) {
        return ApiResponse.ok(files.downloadUrl(id), traceId(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id, HttpServletRequest request) {
        files.delete(id);
        return ApiResponse.ok(traceId(request));
    }

    private String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return value == null ? null : value.toString();
    }
}
