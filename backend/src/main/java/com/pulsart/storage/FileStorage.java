package com.pulsart.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.OptionalLong;

/** The only class that talks to the file storage. The files themselves never pass through our server. */
@Service
public class FileStorage {

    /** Only the start of an upload has to happen within this time. */
    private static final Duration UPLOAD_TIME = Duration.ofMinutes(15);
    /** Long enough to keep listening, short enough that a copied URL soon stops working. */
    private static final Duration DOWNLOAD_TIME = Duration.ofHours(1);

    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    FileStorage(S3Client s3, S3Presigner presigner, @Value("${storage.bucket}") String bucket) {
        this.s3 = s3;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    /**
     * A temporary URL that accepts one file, with exactly this key, type and size.
     * It works only once: ifNoneMatch("*") means "only if there is no file with this key yet".
     * So nobody can replace a version after it was saved or approved.
     */
    public String createUploadUrl(String key, String contentType, long sizeBytes) {
        PutObjectRequest upload = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .contentLength(sizeBytes)
                .ifNoneMatch("*")
                .build();
        PutObjectPresignRequest request = PutObjectPresignRequest.builder()
                .signatureDuration(UPLOAD_TIME)
                .putObjectRequest(upload)
                .build();
        return presigner.presignPutObject(request).url().toString();
    }

    /** A temporary URL that plays or downloads one file. */
    public String createDownloadUrl(String key) {
        GetObjectRequest download = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(DOWNLOAD_TIME)
                .getObjectRequest(download)
                .build();
        return presigner.presignGetObject(request).url().toString();
    }

    /** Asks the storage how big a file is. Empty if the file is not there. */
    public OptionalLong findSize(String key) {
        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        try {
            return OptionalLong.of(s3.headObject(request).contentLength());
        } catch (NoSuchKeyException e) {
            return OptionalLong.empty();
        }
    }
}
