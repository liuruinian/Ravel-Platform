package com.ravel.storage.infrastructure;

import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.port.VirusScanResult;
import com.ravel.storage.port.VirusScanner;

import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClamAvVirusScanner implements VirusScanner {
    private final StorageProperties properties;
    public ClamAvVirusScanner(StorageProperties properties) { this.properties = properties; }

    @Override
    public VirusScanResult scan(InputStream content, String fileName, String contentType, long size) {
        if (!properties.isVirusScanEnabled()) return VirusScanResult.skipped("Virus scanning is disabled by configuration");
        try (Socket socket = new Socket(properties.getVirusScannerHost(), properties.getVirusScannerPort());
             DataOutputStream output = new DataOutputStream(socket.getOutputStream())) {
            socket.setSoTimeout(30_000);
            output.write("zINSTREAM\\0".getBytes(StandardCharsets.US_ASCII));
            byte[] buffer = new byte[8192];
            int read;
            while ((read = content.read(buffer)) >= 0) {
                if (read == 0) continue;
                output.writeInt(read);
                output.write(buffer, 0, read);
            }
            output.writeInt(0);
            output.flush();
            String response = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (response.contains("FOUND")) return VirusScanResult.infected(response);
            if (response.contains("OK")) return VirusScanResult.passed();
            throw new IllegalStateException("Unexpected ClamAV response");
        } catch (Exception exception) {
            throw new IllegalStateException("Virus scanner unavailable", exception);
        }
    }
}
