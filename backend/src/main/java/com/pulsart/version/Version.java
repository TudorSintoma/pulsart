package com.pulsart.version;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

/** One uploaded file of a commission: v1, v2 and so on. The file itself is in object storage. */
@Entity
public class Version {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long commissionId;
    private int number;
    private String fileKey;
    private String fileName;
    private String contentType;
    private long sizeBytes;
    private Instant createdAt;
    private int[] waveform;

    protected Version() {
        // for JPA
    }

    Version(Long commissionId, int number, String fileKey, String fileName, String contentType, long sizeBytes,
            int[] waveform) {
        this.commissionId = commissionId;
        this.number = number;
        this.fileKey = fileKey;
        this.fileName = fileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.waveform = waveform;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getCommissionId() {
        return commissionId;
    }

    public int getNumber() {
        return number;
    }

    /** Only for asking storage for the file, so it stays inside this package. */
    String getFileKey() {
        return fileKey;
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

    /** Null if there is no wave to draw. */
    public int[] getWaveform() {
        return waveform;
    }
}
