package com.ravel.storage.application;

public record StorageDownloadUrlView(String fileId, String url, long expiresInSeconds) { }
