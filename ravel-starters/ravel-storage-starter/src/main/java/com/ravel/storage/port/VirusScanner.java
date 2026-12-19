package com.ravel.storage.port;

import java.io.InputStream;

public interface VirusScanner {
    VirusScanResult scan(InputStream content, String fileName, String contentType, long size);
}
