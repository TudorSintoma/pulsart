package com.pulsart.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/** Connects to any storage that speaks the S3 API. Which one is only a matter of settings. */
@Configuration
class StorageConfig {

    private final URI endpoint;
    private final Region region;
    private final StaticCredentialsProvider credentials;

    /** Puts the bucket in the path (host/bucket/key), because bucket.localhost would not work. */
    private final S3Configuration pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build();

    StorageConfig(@Value("${storage.endpoint}") URI endpoint,
                  @Value("${storage.region}") String region,
                  @Value("${storage.access-key}") String accessKey,
                  @Value("${storage.secret-key}") String secretKey) {
        this.endpoint = endpoint;
        this.region = Region.of(region);
        this.credentials = StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }

    /** Sends requests to the storage. */
    @Bean
    S3Client s3Client() {
        return S3Client.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
    }

    /** Only calculates signed URLs. It never contacts the storage. */
    @Bean
    S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
    }
}
