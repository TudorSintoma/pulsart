package com.pulsart.version;

import java.time.Instant;

/** What a client gets to see of a version, so no id. The file URL only works for a limited time. */
public class SharedVersionDTO {

    private final int number;
    private final String fileName;
    private final Instant createdAt;
    private final String fileUrl;
    private final int[] waveform;

    public SharedVersionDTO(Version version, String fileUrl) {
        this.number = version.getNumber();
        this.fileName = version.getFileName();
        this.createdAt = version.getCreatedAt();
        this.fileUrl = fileUrl;
        this.waveform = version.getWaveform();
    }

    public int getNumber() {
        return number;
    }

    public String getFileName() {
        return fileName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public int[] getWaveform() {
        return waveform;
    }
}
