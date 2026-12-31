package com.pulsart.version;

import java.time.Instant;

/** What the creative gets to see of a version. The file URL is signed and only works for a limited time. */
public class VersionDTO {

    private final Long id;
    private final int number;
    private final String fileName;
    private final String contentType;
    private final long sizeBytes;
    private final Instant createdAt;
    private final String fileUrl;
    private final int[] waveform;

    public VersionDTO(Version version, String fileUrl) {
        this.id = version.getId();
        this.number = version.getNumber();
        this.fileName = version.getFileName();
        this.contentType = version.getContentType();
        this.sizeBytes = version.getSizeBytes();
        this.createdAt = version.getCreatedAt();
        this.fileUrl = fileUrl;
        this.waveform = version.getWaveform();
    }

    public Long getId() {
        return id;
    }

    public int getNumber() {
        return number;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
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
