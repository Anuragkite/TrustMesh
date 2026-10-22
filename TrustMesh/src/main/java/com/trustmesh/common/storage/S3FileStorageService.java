package com.trustmesh.common.storage;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.trustmesh.common.config.AppProperties;
import com.trustmesh.common.exception.BusinessRuleException;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Service
@ConditionalOnProperty(name = "trustmesh.storage.type", havingValue = "s3")
public class S3FileStorageService implements FileStorageService {

    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final String bucket;
    private final Duration presignDuration;

    public S3FileStorageService(AppProperties props, S3Client s3Client, S3Presigner presigner) {
        this.s3Client = s3Client;
        this.presigner = presigner;
        this.bucket = props.storage().s3Bucket();
        this.presignDuration = Duration.ofMinutes(props.storage().presignMinutes());
    }

    @Override
    public String store(String keyPrefix, MultipartFile file) {
        validateFile(file);
        String cleanKey = keyPrefix.replaceAll("^/+", "");
        String filename = UUID.randomUUID() + "-" + sanitize(file.getOriginalFilename());
        String objectKey = cleanKey + "/" + filename;

        try {
            PutObjectRequest putReq = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(file.getContentType())
                    .build();
            s3Client.putObject(putReq, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return "s3://" + bucket + "/" + objectKey;
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload object to S3", e);
        }
    }

    @Override
    public String createDownloadUrl(String fileUrl) {
        String objectKey = fileUrl.replace("s3://" + bucket + "/", "");
        GetObjectRequest getReq = GetObjectRequest.builder().bucket(bucket).key(objectKey).build();
        GetObjectPresignRequest presignReq = GetObjectPresignRequest.builder()
                .signatureDuration(presignDuration)
                .getObjectRequest(getReq)
                .build();
        return presigner.presignGetObject(presignReq).url().toString();
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new BusinessRuleException("Uploaded file cannot be empty");
        if (file.getSize() > 10 * 1024 * 1024) throw new BusinessRuleException("File exceeds 10MB limit");
        String ct = file.getContentType();
        if (ct == null || (!ct.equals("application/pdf") && !ct.equals("image/png") && !ct.equals("image/jpeg"))) {
            throw new BusinessRuleException("Only PDF, PNG, and JPEG files are permitted");
        }
    }

    private String sanitize(String name) {
        if (name == null) return "file";
        return Paths.get(name).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}