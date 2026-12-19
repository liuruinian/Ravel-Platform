package com.ravel.storage.port;

public record VirusScanResult(boolean clean, String status, String message) {
    public static VirusScanResult passed() { return new VirusScanResult(true, "CLEAN", "Virus scan passed"); }
    public static VirusScanResult skipped(String reason) { return new VirusScanResult(true, "SKIPPED", reason); }
    public static VirusScanResult infected(String message) { return new VirusScanResult(false, "INFECTED", message); }
}
