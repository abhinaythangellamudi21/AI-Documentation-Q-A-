package com.aidocqa.backend.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
@Slf4j
public class StorageService {

    private final String storageType;
    private final Path localStoragePath;
    private S3Client s3Client;
    private final String bucket;
    private final String endpoint;
    private final String accessKey;
    private final String secretKey;

    public StorageService(
            @Value("${storage.type:local}") String storageType,
            @Value("${storage.local.path:./storage}") String localPath,
            @Value("${storage.minio.endpoint:http://localhost:9000}") String endpoint,
            @Value("${storage.minio.access-key:minioadmin}") String accessKey,
            @Value("${storage.minio.secret-key:minioadmin}") String secretKey,
            @Value("${storage.minio.bucket:aidocqa-files}") String bucket) {
        this.storageType = storageType;
        this.localStoragePath = Paths.get(localPath).toAbsolutePath();
        this.endpoint = endpoint;
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.bucket = bucket;
    }

    @PostConstruct
    public void init() throws IOException {
        if ("local".equalsIgnoreCase(storageType)) {
            Files.createDirectories(localStoragePath);
            log.info("Using LOCAL filesystem storage at: {}", localStoragePath);
        } else {
            s3Client = S3Client.builder()
                    .endpointOverride(URI.create(endpoint))
                    .credentialsProvider(StaticCredentialsProvider.create(
                            AwsBasicCredentials.create(accessKey, secretKey)))
                    .region(Region.US_EAST_1)
                    .forcePathStyle(true)
                    .build();
            log.info("Using S3/MinIO storage at: {} bucket={}", endpoint, bucket);
        }
    }

    public String uploadFile(MultipartFile file) {
        String filename = file.getOriginalFilename() == null ? "file.pdf" : file.getOriginalFilename();
        String key = "documents/" + UUID.randomUUID() + "-" + filename;
        try {
            if ("local".equalsIgnoreCase(storageType)) {
                Path target = localStoragePath.resolve(key);
                Files.createDirectories(target.getParent());
                Files.copy(file.getInputStream(), target);
            } else {
                s3Client.putObject(
                        PutObjectRequest.builder().bucket(bucket).key(key)
                                .contentType(file.getContentType()).build(),
                        RequestBody.fromInputStream(file.getInputStream(), file.getSize())
                );
            }
            log.info("Uploaded file: {}", key);
            return key;
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload file: " + e.getMessage(), e);
        }
    }

    public InputStream downloadFile(String key) {
        try {
            if ("local".equalsIgnoreCase(storageType)) {
                return new FileInputStream(localStoragePath.resolve(key).toFile());
            } else {
                return s3Client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to download file: " + e.getMessage(), e);
        }
    }

    public void deleteFile(String key) {
        try {
            if ("local".equalsIgnoreCase(storageType)) {
                Files.deleteIfExists(localStoragePath.resolve(key));
            } else {
                s3Client.deleteObject(b -> b.bucket(bucket).key(key));
            }
        } catch (IOException e) {
            log.warn("Failed to delete file {}: {}", key, e.getMessage());
        }
    }
}
