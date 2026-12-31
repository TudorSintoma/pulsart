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
    void uploadUrlIsForOneFileAndExpires() {
        String url = storage.createUploadUrl("commissions/1/mix.wav", "audio/wav", 1000);

        assertTrue(url.startsWith("http://localhost:8333/pulsart/commissions/1/mix.wav?"));
        assertTrue(url.contains("X-Amz-Expires=900"));
        // The storage refuses the upload if the type or the size differs from what we signed
        assertTrue(url.contains("X-Amz-SignedHeaders=content-length%3Bcontent-type%3Bhost"));
    }

    @Test
    void urlsNeverContainTheSecretKey() {
        assertFalse(storage.createUploadUrl("a.wav", "audio/wav", 1000).contains("test-secret-key"));
        assertFalse(storage.createDownloadUrl("a.wav").contains("test-secret-key"));
    }
}
