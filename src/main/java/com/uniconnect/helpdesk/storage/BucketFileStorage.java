package com.uniconnect.helpdesk.storage;

import com.uniconnect.helpdesk.service.FileUploads;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.IOException;
import java.util.Optional;

// Keeps files in an S3-compatible bucket. The bucket stays private: files are only sent through the app,
// which checks who is allowed to open them.
public class BucketFileStorage implements FileStorage {

    private final S3Client s3;
    private final String bucket;

    public BucketFileStorage(S3Client s3, String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    @Override
    public void save(String name, MultipartFile file) {
        String key = FileStorage.cleanName(name);
        try {
            s3.putObject(request -> request.bucket(bucket).key(key).contentType(FileUploads.contentType(key)),
                    RequestBody.fromBytes(file.getBytes()));
        } catch (IOException | SdkException e) {
            throw new StorageException("The file could not be saved. Please try again.", e);
        }
    }

    // Uploads are limited to 5MB, so a file is small enough to read in one go
    @Override
    public Optional<Resource> load(String name) {
        try {
            byte[] content = s3.getObjectAsBytes(request -> request.bucket(bucket).key(FileStorage.cleanName(name)))
                    .asByteArray();
            return Optional.of(new ByteArrayResource(content));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (SdkException e) {
            throw new StorageException("The file could not be opened. Please try again.", e);
        }
    }

    @Override
    public void delete(String name) {
        try {
            s3.deleteObject(request -> request.bucket(bucket).key(FileStorage.cleanName(name)));
        } catch (SdkException e) {
            throw new StorageException("The file could not be deleted.", e);
        }
    }
}
