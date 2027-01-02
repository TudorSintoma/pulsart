package com.pulsart.storage;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Signing is only a calculation, so these tests need no running storage. */
class FileStorageTests {

    private final StorageConfig config = new StorageConfig(
            URI.create("http://localhost:8333"), "us-east-1", "test-access-key", "test-secret-key");
    private final FileStorage storage = new FileStorage(config.s3Client(), config.s3Presigner(), "pulsart");

    @Test
    void uploadUrlIsForOneNewFileAndExpires() {
        String url = storage.createUploadUrl("commissions/1/mix.wav", "audio/wav", 1000);

        assertTrue(url.startsWith("http://localhost:8333/pulsart/commissions/1/mix.wav?"));
        assertTrue(url.contains("X-Amz-Expires=900"));
        // The storage refuses the upload if one of these differs from what we signed.
        // if-none-match is what stops a second upload from replacing the first.
        assertTrue(url.contains("X-Amz-SignedHeaders=content-length%3Bcontent-type%3Bhost%3Bif-none-match"));
    }

    @Test
    void urlsNeverContainTheSecretKey() {
        assertFalse(storage.createUploadUrl("a.wav", "audio/wav", 1000).contains("test-secret-key"));
        assertFalse(storage.createDownloadUrl("a.wav").contains("test-secret-key"));
    }
}
