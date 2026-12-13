package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.storage.BucketFileStorage;
import com.uniconnect.helpdesk.storage.FileStorage;
import com.uniconnect.helpdesk.storage.LocalFileStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.net.URI;
import java.nio.file.Path;

// Uploads go to a bucket when one is configured, and to the uploads folder otherwise
@Configuration
public class StorageConfig {

    private static final Logger logger = LoggerFactory.getLogger(StorageConfig.class);

    @Bean
    public FileStorage fileStorage(@Value("${app.storage.bucket:}") String bucket,
                                   @Value("${app.storage.endpoint:}") String endpoint,
                                   @Value("${app.storage.region:auto}") String region,
                                   @Value("${app.storage.access-key:}") String accessKey,
                                   @Value("${app.storage.secret-key:}") String secretKey) {
        if (bucket.isBlank()) {
            logger.info("Uploaded files are kept in the uploads folder");
            return new LocalFileStorage(Path.of("uploads"));
        }
        logger.info("Uploaded files are kept in the bucket {}", bucket);
        return new BucketFileStorage(s3Client(endpoint, region, accessKey, secretKey), bucket);
    }

    static S3Client s3Client(String endpoint, String region, String accessKey, String secretKey) {
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                // Not every S3-compatible provider supports AWS's chunked uploads and newer checksums
                .serviceConfiguration(settings -> settings.chunkedEncodingEnabled(false))
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED);
        // AWS itself needs no endpoint; other providers do
        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint)).forcePathStyle(true);
        }
        return builder.build();
    }
}
