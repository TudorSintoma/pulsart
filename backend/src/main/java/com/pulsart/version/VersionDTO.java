package com.pulsart.version;

import java.time.Instant;

/** What the browser gets to see of a version. Leaves out the file key, because it is not needed there. */
public class VersionDTO {

    private final Long id;
    private final int number;
    private final String fileName;
    private final String contentType;
    private final long sizeBytes;
    private final Instant createdAt;

    public VersionDTO(Version version) {
        this.id = version.getId();
        this.number = version.getNumber();
        this.fileName = version.getFileName();
        this.contentType = version.getContentType();
        this.sizeBytes = version.getSizeBytes();
        this.createdAt = version.getCreatedAt();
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
}
